package com.liomix.virgo.feature.proxy

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.common.switchMode
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.repository.ActiveNodeWatcher
import com.liomix.virgo.data.repository.ProxyRepository
import com.liomix.virgo.data.repository.TunnelRepository
import com.liomix.virgo.data.repository.SubscriptionRepository
import com.liomix.virgo.data.store.ProxyModeStore
import com.liomix.virgo.data.store.UiPreferences
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.model.TunnelMode
import com.liomix.virgo.model.sortedFor
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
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
    private val tunnel = TunnelRepository.instance(application)
    private val preferences = UiPreferences.instance(application)

    // 模式与首页共用同一份：两个页面各持一个 StateFlow 的话，切了模式回首页还是旧值。
    private val mode = ProxyModeStore.mode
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

    /** 说完就该消失的一句话（切了模式、切换没成功…）。接线层收集它去弹 toast。 */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** 这一片节点里，哪些订阅已经"静默补测"过一遍了。 */
    private val autoTested = mutableSetOf<String>()

    init {
        // 当前节点的心跳：代理页顶上看的就是这个数，换节点后 30 秒内会自动补一次。
        ActiveNodeWatcher.instance(application).ensureStarted()

        // 进页面时如果这一片**一个延迟都没有**，静默测一遍。
        //
        // 只测这一次：测出来的数活在快照里，下次再进来还在，所以不会每进一次页面就
        // 把所有节点重新握一遍手。全都没测通的情况也不会反复重试 —— `autoTested` 记着。
        viewModelScope.launch {
            proxies.snapshots.collect { snapshots ->
                val subscription = currentSubscription.value ?: return@collect
                val snapshot = snapshots[subscription.id] ?: return@collect
                if (snapshot.nodes.isEmpty()) return@collect
                if (snapshot.delays.isNotEmpty() || snapshot.testing != null) return@collect
                if (!autoTested.add(subscription.id)) return@collect
                proxies.testDelays(subscription)
            }
        }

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
        preferences.stripNodePrefix,
    ) { mode, sort, subscription, snapshots, stripNodePrefix ->
        val snapshot = subscription?.let { snapshots[it.id] }

        ProxyUiState(
            mode = mode,
            sort = sort,
            stripNodePrefix = stripNodePrefix,
            section = subscription?.let { current ->
                ProxySection(
                    subscription = current,
                    nodes = displayNodes(
                        nodes = snapshot?.nodes.orEmpty(),
                        delays = snapshot?.delays.orEmpty(),
                        sort = sort,
                        selectedNode = current.selectedNode,
                    ),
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
        viewModelScope.launch {
            // 先落盘（下次启动用它），再推给内核（正在跑就即时切）。
            subscriptions.selectNode(subscription.id, name)
            // 没跑就不要推：内核没起来时 patch 一定失败，而下次启动会自动带上这个选择。
            if (tunnel.running.value) tunnel.applyNodeSelection(name)
        }
    }

    /** 重新读一次配置（错误页上的"重试"）。 */
    fun reload() {
        currentSubscription.value?.let(proxies::reload)
    }

    /**
     * 页面上的"刷新"手势：有节点就重测延迟，还没读到节点就重读配置。
     *
     * 为什么要分这两种：下拉时用户想看的是"现在的延迟"，那只有重测能给；而如果上一次
     * 还卡在读配置（一条节点都没有），重测无从谈起，这时候重读才是他想要的。
     */
    fun refresh() {
        val subscription = currentSubscription.value ?: return
        val snapshot = proxies.snapshots.value[subscription.id]
        if (snapshot?.nodes.isNullOrEmpty()) {
            proxies.reload(subscription)
        } else {
            proxies.testDelays(subscription)
        }
    }

    /** 测一遍这一片节点的延迟。已经在测时仓库自己会忽略。 */
    fun testDelays() {
        currentSubscription.value?.let(proxies::testDelays)
    }

    /**
     * 切隧道模式（规则栏）。
     *
     * 与首页那张卡上的「模式」下拉走同一个 [switchMode]：跑着时先推内核、接住了才改界面，
     * 没跑时只记下来等下次启动。切换结果会从 [messages] 说一句 —— 模式改的是配置，
     * 后台要重载一次，不给一句话，用户按完看不出发生了什么。
     */
    fun changeMode(next: TunnelMode) {
        if (next == ProxyModeStore.mode.value) return
        viewModelScope.launch {
            _messages.emit(switchMode(next, tunnel))
        }
    }

    /** 换排序。纯显示顺序，不落盘、不发请求。 */
    fun changeSort(next: ProxySort) {
        sort.value = next
    }

    /**
     * 把"配置里的节点"变成"界面上的节点"：填上延迟与选中，按当前排序排好。
     *
     * ## 为什么要缓存顺序
     *
     * 测速时每测完一个节点，快照就换一代（延迟表变了），节点清单却没变。按默认 / 名称
     * 排序的结果只取决于名字，本来不必重算 —— 不缓存的话，每条测速结果都要拿中文 Collator
     * 把几百个名字重排一遍，滚动时就会跟这些白工抢主线程。
     *
     * 所以"按名字排好的那份"按 (清单引用, 排序方式) 记下来：仓库在配置没换时给回的是
     * 同一个 `List` 实例，用引用比较就能 O(1) 判断要不要重排。
     *
     * 按延迟排序必须每次重排：顺序本来就跟着延迟走，这正是用户要看的东西。
     */
    private fun displayNodes(
        nodes: List<ProxyNode>,
        delays: Map<String, Int>,
        sort: ProxySort,
        selectedNode: String?,
    ): List<ProxyNode> {
        val merged = if (sort == ProxySort.Delay) nodes else cachedOrder(nodes, sort)

        val display = merged.map { node ->
            // 选中是订阅上的一个字段（用户的选择），延迟是测出来的（运行时的事实），
            // 两者都在这里才会合到节点上。
            node.copy(delay = delays[node.name], selected = node.name == selectedNode)
        }

        return if (sort == ProxySort.Delay) display.sortedFor(ProxySort.Delay) else display
    }

    private var orderCache: OrderCache? = null

    private fun cachedOrder(nodes: List<ProxyNode>, sort: ProxySort): List<ProxyNode> {
        val cache = orderCache
        if (cache != null && cache.source === nodes && cache.sort == sort) return cache.ordered

        val ordered = nodes.sortedFor(sort)
        orderCache = OrderCache(nodes, sort, ordered)
        return ordered
    }

    /** 排好序的一份：只在这几项变化时失效。 */
    private class OrderCache(
        val source: List<ProxyNode>,
        val sort: ProxySort,
        val ordered: List<ProxyNode>,
    )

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
