package com.liomix.virgo.feature.proxy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.repository.ProxyRepository
import com.liomix.virgo.data.repository.SubscriptionRepository
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.model.TunnelMode
import com.liomix.virgo.model.sortedFor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 代理页的接线层。
 *
 * 三件事：**哪片节点区**、**这一片怎么排**、**隧道什么模式**。
 *
 * ## 换订阅为什么是"自动"的
 *
 * 订阅列表在 [SubscriptionRepository] 里、节点在 [ProxyRepository] 里，都是进程内唯一的
 * 一份。这里不另存"当前订阅的节点"，只把「选中 id」与这两份状态一起看着：id 变了、
 * 那条订阅被删了、节点拉回来了、测速出了新数 —— 任何一件发生，节段自己重算。
 * 页面没有任何"刷新节点"的动作可调，也就没有忘记调的可能。
 *
 * 删订阅那种情况是免费得到的：选中的 id 不在了，[currentSubscription] 落到第一条；
 * 列表也空了，section 变 `null`，页面回到空状态。
 */
class ProxyViewModel(application: Application) : AndroidViewModel(application) {

    private val subscriptions = SubscriptionRepository.instance(application)
    private val proxies = ProxyRepository.instance(application)

    private val mode = MutableStateFlow(TunnelMode.Rule)
    private val sort = MutableStateFlow(ProxySort.Default)

    /**
     * 选中的订阅 id。
     *
     * 订阅那边的「选中」还没做，所以默认 `null` —— 此时按列表第一条算，页面立刻有东西可看。
     * 等选中落了地（订阅卡上加一枚勾，或设置里选默认订阅），把那个状态接到
     * [selectSubscription] 上即可，这片节点区不用改一行。
     */
    private val selectedId = MutableStateFlow<String?>(null)

    /** 当前该显示哪条订阅：显式选中优先；它被删了或从没选过，就看第一条。 */
    private val currentSubscription: StateFlow<Subscription?> =
        combine(subscriptions.items, selectedId) { items, id ->
            items.firstOrNull { it.id == id } ?: items.firstOrNull()
        }.stateIn(
            scope = viewModelScope,
            // 不在页面里也要跟着变：切走之后订阅被改了，切回来不能还是旧的。
            started = SharingStarted.Eagerly,
            initialValue = subscriptions.items.value.firstOrNull(),
        )

    init {
        // 换订阅 → 让仓库把它的节点准备好（有缓存时是空操作）。
        // 放在 init 里而不是界面里：这是数据的事，页面不该负责"记得去加载"。
        viewModelScope.launch {
            currentSubscription
                .map { it?.id }
                .distinctUntilChanged()
                .collect { id ->
                    subscriptions.items.value.firstOrNull { it.id == id }
                        ?.let(proxies::ensureLoaded)
                }
        }
    }

    val uiState: StateFlow<ProxyUiState> = combine(
        mode,
        sort,
        currentSubscription,
        proxies.snapshots,
    ) { mode, sort, subscription, snapshots ->
        val snapshot = subscription?.let { snapshots[it.id] }

        ProxyUiState(
            mode = mode,
            sort = sort,
            section = subscription?.let { current ->
                ProxySection(
                    subscription = current,
                    nodes = snapshot?.nodes.orEmpty()
                        // 选中是订阅上的一个字段（用户的选择），节点清单是配置的（服务端给的事实），
                        // 两者在这里才会合。
                        .map { node -> node.copy(selected = node.name == current.selectedNode) }
                        .sortedFor(sort),
                    // 还没有快照 = 刚开始读。当成"加载中"，界面才不会先闪一下"没有节点"。
                    loading = snapshot?.loading ?: true,
                    error = snapshot?.error,
                    testing = snapshot?.testing,
                )
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(StopTimeoutMs),
        initialValue = initialState(),
    )

    /** 换一片节点区。订阅那边的「选中」做好之后，由它来调这里。 */
    fun selectSubscription(id: String?) {
        selectedId.value = id
    }

    /**
     * 选中一个节点。
     *
     * 写进订阅数据（落盘），节点清单不动 —— 选中不是"重新拉一次配置"的理由。
     * 接上内核之后，这里要在写盘之后补一次 `patchSelector`。
     */
    fun selectNode(name: String) {
        val subscription = currentSubscription.value ?: return
        viewModelScope.launch { subscriptions.selectNode(subscription.id, name) }
    }

    /** 重新读一次配置（错误页上的"重试"）。 */
    fun reload() {
        currentSubscription.value?.let(proxies::reload)
    }

    /** 测一遍这一片节点的延迟。已经在测时仓库自己会忽略。 */
    fun testDelays() {
        currentSubscription.value?.let(proxies::testDelays)
    }

    /**
     * 切隧道模式。
     *
     * 现在只改页面上的那一格：真正的模式要过内核（`patchMode`），而 UI 还没接服务层。
     * 接上之后这里改成"先请求、成功后由内核推回来的状态覆盖"，而不是本地直接改 ——
     * 否则会出现"界面上写着全局，实际还在走规则"。
     */
    fun changeMode(next: TunnelMode) {
        mode.value = next
    }

    /** 换排序。纯显示顺序，不落盘、不发请求。 */
    fun changeSort(next: ProxySort) {
        sort.value = next
    }

    private fun initialState(): ProxyUiState {
        val subscription = currentSubscription.value
        return ProxyUiState(
            mode = mode.value,
            sort = sort.value,
            section = subscription?.let {
                ProxySection(subscription = it, nodes = emptyList(), loading = true)
            },
        )
    }

    private companion object {
        /** 页面切走超过这个时间就停止收集，回来再重新订阅。与订阅页同一个值。 */
        const val StopTimeoutMs = 5_000L
    }
}
