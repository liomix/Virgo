package com.liomix.virgo.feature.home

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.data.repository.SubscriptionRepository
import com.liomix.virgo.data.repository.TunnelRepository
import com.liomix.virgo.data.repository.TunnelStart
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

    private val starting = MutableStateFlow(false)

    /** 要弹 VPN 授权窗的 Intent。Activity 侧拿去 launch。 */
    private val _consent = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val consent: SharedFlow<Intent> = _consent.asSharedFlow()

    /** 说完就该消失的一句话（启动失败、没订阅、拒绝授权）。 */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<HomeUiState> = combine(tunnel.running, starting) { running, starting ->
        HomeUiState(running = running, starting = starting)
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
                        if (up == null) _messages.emit("启动没有成功，看通知栏里的原因")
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
    }
}
