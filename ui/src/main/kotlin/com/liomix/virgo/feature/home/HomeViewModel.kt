package com.liomix.virgo.feature.home

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.model.TrafficSpeed
import com.liomix.virgo.data.repository.ActiveNodeWatcher
import com.liomix.virgo.data.repository.ProxyRepository
import com.liomix.virgo.data.repository.SubscriptionRepository
import com.liomix.virgo.data.repository.TunnelRepository
import com.liomix.virgo.data.repository.TrafficRepository
import com.liomix.virgo.data.repository.TunnelStart
import com.liomix.virgo.common.switchMode
import com.liomix.virgo.common.withoutNodePrefix
import com.liomix.virgo.data.store.DailyUsage
import com.liomix.virgo.data.store.ProxyModeStore
import com.liomix.virgo.data.store.UiPreferences
import com.liomix.virgo.model.TunnelMode
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 首页状态持有者：一次启停 = 把订阅交给后台 → 要 VPN 授权 → 等服务广播。
 *
 * ## 为什么授权这件事从这里抛出
 *
 * `VpnService.prepare` 给的是一个 Intent，只有 Activity 能拿它弹窗。ViewModel 不该、
 * 也没法自己弹，于是把 Intent 从 [consent] 这条一次性通道递出去，由接线层去 launch。
 * 授权回来后调 [onConsentResult] —— 从这里重走一遍启动，第二次 prepare 会直接返回 null。
 *
 * 这样 ViewModel 里没有 Context 的滥用，Activity 也只需要"launch 一个 Intent、回报结果"。
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val subscriptions = SubscriptionRepository.instance(application)
    private val tunnel = TunnelRepository.instance(application)
    private val proxies = ProxyRepository.instance(application)
    private val preferences = UiPreferences.instance(application)
    private val traffic = TrafficRepository.instance(application)
    private val dailyUsage = DailyUsage.instance(application)

    private val starting = MutableStateFlow(false)

    /** 要弹 VPN 授权窗的 Intent。Activity 侧拿去 launch。 */
    private val _consent = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val consent: SharedFlow<Intent> = _consent.asSharedFlow()

    /** 说完就该消失的一句话（启动失败、没订阅、拒绝授权）。 */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /**
     * 当前订阅：与代理页同一套约定 —— 订阅列表的"选中"还没做，先按第一条。
     *
     * 用 `Eagerly` 而不是等页面订阅：切走之后订阅被改了（改名、更新用量），回来不能还是旧的。
     */
    private val currentSubscription: StateFlow<Subscription?> = subscriptions.items
        .map { it.firstOrNull() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = subscriptions.items.value.firstOrNull(),
        )

    init {
        // 首页要显示"走的是谁"，节点名与延迟都在配置里。所以换订阅时让仓库把那一份准备好
        // —— 与代理页同一套（有缓存时是空操作，不会重复下载）。
        //
        // 代价是冷启动会拉一次配置：这是用户自己的订阅地址，且本来打开代理页也要拉。
        // 拉失败不影响界面 —— 节点名还在（存在订阅上），延迟显示成一条短横线。
        viewModelScope.launch {
            currentSubscription
                .map { it?.id }
                .distinctUntilChanged()
                .collect { id ->
                    subscriptions.items.value.firstOrNull { it.id == id }
                        ?.let(proxies::ensureLoaded)
                }
        }

        // 当前节点的心跳：启动 / 换节点 / 每 30 秒测一次，首页那张卡读的就是它。
        ActiveNodeWatcher.instance(application).ensureStarted()

        // 用量得自己会动。
        //
        // 「今日用量 / 本期剩余」本质上是**机场那边的账**，不是本机状态：它能变的唯一契机是
        // 去问一次订阅地址。而 `refresh` 只读响应头（`subscription-userinfo`）就断开，不是把
        // 几兆配置拉一遍 —— 所以可以每分钟问一次而不心疼。
        //
        // 只在隧道跑着时问：没连上时用量不会变，问了也是白问（还多耗一次网络）。
        viewModelScope.launch {
            while (isActive) {
                if (tunnel.running.value) {
                    currentSubscription.value
                        ?.takeIf { System.currentTimeMillis() - it.updatedAt > UsageRefreshMs }
                        ?.let { subscriptions.refresh(it.id) }
                }
                delay(UsageRefreshMs)
            }
        }
    }

    /**
     * 当前订阅 + 一条显示偏好。
     *
     * 合成一个值只是为了让 [uiState] 那边仍是五个输入 —— `combine` 的类型化重载最多五个，
     * 多一个就得退回数组版本，那个版本会丢掉类型。
     */
    private data class Current(val subscription: Subscription?, val stripPrefix: Boolean)

    private val current: Flow<Current> = combine(
        currentSubscription,
        preferences.stripNodePrefix,
    ) { subscription, stripPrefix -> Current(subscription, stripPrefix) }

    /**
     * 速率：只在跑起来的时候问，停了就断开 —— 冷流没人收集自然停，
     * 不会在后台一直轮询。
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val speed: Flow<TrafficSpeed> = tunnel.running.flatMapLatest { running ->
        if (running) traffic.stream() else flowOf(TrafficSpeed.Idle)
    }

    /** 运行态三件套合成一个值：`combine` 的类型化重载只到五个。 */
    private data class Status(
        val running: Boolean,
        val starting: Boolean,
        val speed: TrafficSpeed,
    )

    private val status: Flow<Status> = combine(tunnel.running, starting, speed) { running, starting, speed ->
        Status(running, starting, speed)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        status,
        current,
        proxies.snapshots,
        ProxyModeStore.mode,
    ) { status, current, snapshots, mode ->
        val subscription = current.subscription
        val snapshot = subscription?.let { snapshots[it.id] }

        // 走的是谁：用户选过就按选的，没选过就是配置里的第一个（也是内核的默认）。
        // 延迟按**原名**去查（延迟表是按原名索引的），显示名才走前缀过滤。
        val nodeName = subscription?.selectedNode ?: snapshot?.nodes?.firstOrNull()?.name

        HomeUiState(
            running = status.running,
            starting = status.starting,
            mode = mode,
            speed = status.speed,
            node = nodeName?.let { name ->
                HomeNodeInfo(
                    name = if (current.stripPrefix) name.withoutNodePrefix() else name,
                    delay = snapshot?.delays?.get(name),
                )
            },
            usage = subscription?.traffic?.let { traffic ->
                HomeUsage(
                    // 今日用量按订阅的累计值做差，见 DailyUsage。
                    todayUsed = dailyUsage.todayUsed(subscription.id, traffic.used),
                    remaining = traffic.remaining,
                    metered = traffic.hasQuota,
                )
            },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(StopTimeoutMs),
        initialValue = HomeUiState(running = tunnel.running.value),
    )

    /** 按下电源键：在跑就停，否则启动。启动中再按不会叠加一次。 */
    fun toggle() {
        if (uiState.value.starting) return
        if (uiState.value.running) {
            tunnel.stop()
            return
        }
        start()
    }

    /**
     * 换分流模式（首页那张卡上的「模式」下拉）。
     *
     * 与代理页的规则栏走的是同一个 [switchMode]：动作、判定、文案都只有一份。
     * 已经是这一档就不动 —— 否则每点一次都会弹一句"已切换到…"，像是又切了一回。
     */
    fun changeMode(next: TunnelMode) {
        if (next == ProxyModeStore.mode.value) return
        viewModelScope.launch {
            _messages.emit(switchMode(next, tunnel))
        }
    }

    /** 授权窗的结果。拒绝了就停在"未启动"，并说一句为什么。 */
    fun onConsentResult(granted: Boolean) {
        if (!granted) {
            _messages.tryEmit("没有 VPN 授权，接管不了流量")
            return
        }
        start()
    }

    private fun start() {
        // 启动用的是"当前订阅"：订阅页的选中还没做，先按列表第一条 —— 与代理页同一套约定。
        val subscription = subscriptions.items.value.firstOrNull()
        if (subscription == null) {
            _messages.tryEmit("还没有订阅，先去订阅页导入")
            return
        }

        viewModelScope.launch {
            starting.value = true
            try {
                when (val result = tunnel.start(subscription)) {
                    // 服务被拉起来了，但"拉起来"和"跑上了"是两件事：等它真的报 running。
                    // 等不到说明内核没起来（配置坏、端口被占…），得说一句 ——
                    // 否则按钮会默默回到"已停止"，用户以为是没按上。
                    TunnelStart.Started -> {
                        val up = withTimeoutOrNull(StartTimeoutMs) {
                            tunnel.running.first { it }
                        }
                        if (up == null) {
                            _messages.emit("启动没有成功，看通知栏里的原因")
                        } else {
                            // 内核起好了，才轮到"用哪个节点"这一步：配置里那份默认选择
                            // 是机场定的，不一定是用户在这台机器上选的那个。
                            subscription.selectedNode?.let { tunnel.applyNodeSelection(it) }
                            // 模式同理：界面上写着"全局"，内核不能还在走规则。
                            tunnel.applyMode(ProxyModeStore.mode.value)
                        }
                    }
                    is TunnelStart.NeedsPermission -> _consent.emit(result.intent)
                    is TunnelStart.Failed -> _messages.emit(result.message)
                }
            } finally {
                starting.value = false
            }
        }
    }

    private companion object {
        /** 页面切走超过这个时间就停止收集。与订阅页、代理页同一个值。 */
        const val StopTimeoutMs = 5_000L

        /** 拉服务之后等它自己报"跑起来了"的上限。 */
        const val StartTimeoutMs = 10_000L

        /**
         * 用量刷新间隔。
         *
         * 一分钟：机场那边的用量本来也不是秒级更新的，问得再勤只是多几次空手而归；
         * 而一分钟足够让用户"看了一眼，数字在动"。
         */
        const val UsageRefreshMs = 60_000L
    }
}
