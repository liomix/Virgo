package com.liomix.virgo.feature.proxy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.repository.SubscriptionRepository
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.model.TunnelMode
import com.liomix.virgo.model.sortedFor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * 代理页的接线层。
 *
 * 三件事：**哪片节点区**、**这一片怎么排**、**隧道什么模式**。
 *
 * ## 换订阅为什么是"自动"的
 *
 * 订阅列表在 [SubscriptionRepository] 里是进程内唯一的一份 `StateFlow`。这里不再另存
 * 一份"当前订阅的节点"，而是把「选中 id」与那份列表一起看着：id 变了、或那条订阅被删了，
 * [section] 就换一片 —— 页面没有任何"刷新节点"的动作可调，也就没有忘记调的可能。
 *
 * 删订阅那种情况是免费得到的：选中的 id 不在了，[currentSubscription] 落到第一条，
 * [flatMapLatest] 跟着换一片。若列表也空了，section 变 `null`，页面回到空状态。
 */
class ProxyViewModel(application: Application) : AndroidViewModel(application) {

    private val subscriptions = SubscriptionRepository.instance(application)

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
    private val currentSubscription = combine(subscriptions.items, selectedId) { items, id ->
        items.firstOrNull { it.id == id } ?: items.firstOrNull()
    }

    /**
     * 当前这一片节点区。
     *
     * `map { id } + distinctUntilChanged` 是这一段的关键：订阅列表里任何一条的用量刷新
     * 都会让 `items` 发一次新值，但**那条订阅没换**，不该把节点重新取一遍 —— 否则后台
     * 每刷一次用量，用户的节点列表就闪一下。
     *
     * 只有 id 真的变了，[flatMapLatest] 才取消上一次、换一份新的。取消这件事同样重要：
     * 来回切得快时，不会有两个订阅的节点先后写进同一个状态。
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val section: Flow<ProxySection?> = currentSubscription
        .map { it?.id }
        .distinctUntilChanged()
        .flatMapLatest { id ->
            flow {
                val subscription = subscriptions.items.value.firstOrNull { it.id == id }
                emit(subscription?.let { ProxySection(it, nodesOf(it)) })
            }
        }

    val uiState: StateFlow<ProxyUiState> =
        combine(mode, sort, section, currentSubscription) { mode, sort, section, subscription ->
            // section 与 subscription 是两条流：切换的那一帧可能一个新、一个旧。
            // id 对不上就先当作没有节点 —— 宁可空一帧，也不要把上一个订阅的节点挂在
            // 新订阅的名字下面（那会让人以为新订阅里就是这些节点）。
            val nodes = section
                ?.takeIf { it.subscription.id == subscription?.id }
                ?.nodes
                .orEmpty()

            ProxyUiState(
                mode = mode,
                sort = sort,
                section = subscription?.let { ProxySection(it, nodes.sortedFor(sort)) },
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(StopTimeoutMs),
            // 首帧直接从仓库的当前值算：切到这一页时列表早就加载好了，
            // 不要先给一帧 "null" 再跳成内容。
            initialValue = ProxyUiState().let { initial ->
                val subscription = subscriptions.items.value.firstOrNull()
                initial.copy(
                    section = subscription?.let {
                        ProxySection(it, nodesOf(it).sortedFor(initial.sort))
                    },
                )
            },
        )

    /** 换一片节点区。订阅那边的「选中」做好之后，由它来调这里。 */
    fun selectSubscription(id: String?) {
        selectedId.value = id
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

    /**
     * 一个订阅的节点。
     *
     * 现在恒为空：节点是内核的运行时数据（`Clash.queryGroup`），UI 还没接服务层。
     * 这里不造占位节点 —— 卡片、排序、换订阅的联动都已经就位，等真数据从这里进来，
     * 页面一行都不用改。
     */
    @Suppress("UNUSED_PARAMETER")
    private fun nodesOf(subscription: Subscription): List<ProxyNode> = emptyList()

    private companion object {
        /** 页面切走超过这个时间就停止收集，回来再重新订阅。与订阅页同一个值。 */
        const val StopTimeoutMs = 5_000L
    }
}
