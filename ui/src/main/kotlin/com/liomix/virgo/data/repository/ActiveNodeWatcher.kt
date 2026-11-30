package com.liomix.virgo.data.repository

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 「当前节点」的心跳：只测正在用的那一颗，定期重测。
 *
 * ## 为什么只测一颗
 *
 * 整片节点动辄几十上百条，每条一次 TCP 握手 —— 自动跑这个，等于让手机一直在发连接，
 * 用户还会以为自己在被扫描。而界面真正要回答的只有一个数：**此刻走的这条线，快不快**。
 * 所以：整片节点仍然手动测（代理页顶栏 / 下拉），当前节点由这里一直有心跳。
 *
 * ## 什么时候测
 *
 * - 隧道跑起来的那一刻；
 * - 换了节点的那一刻；
 * - 之后每 [HeartbeatMs] 一次。
 *
 * 不跑的时候完全不测：没有"当前节点"可言，测了也没人看。
 *
 * ## 为什么是单例
 *
 * 首页与代理页显示的是同一颗节点的同一个数。各起一个心跳，两边会各握手一次、数字还会
 * 相差几百毫秒 —— 看起来像界面在抖。收成一个之后，两个页面读的都是同一份快照。
 */
class ActiveNodeWatcher private constructor(
    private val proxies: ProxyRepository,
    private val subscriptions: SubscriptionRepository,
    private val tunnel: TunnelRepository,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)

    /**
     * 现在该测谁；`null` = 不用测（没跑 / 没订阅 / 没有节点）。
     *
     * 只放 id 与节点名：订阅对象本身会因为"用量刷新"这类无关变化换实例，
     * 带上它会让心跳跟着多测几次。
     */
    private data class Target(val subscriptionId: String, val nodeName: String)

    private val target: Flow<Target?> = combine(
        tunnel.running,
        subscriptions.items,
        proxies.snapshots,
    ) { running, items, snapshots ->
        if (!running) return@combine null
        val subscription = items.firstOrNull() ?: return@combine null
        // 与代理页同一套约定：用户选过就按选的，没选过就是配置里的第一个。
        val nodeName = subscription.selectedNode
            ?: snapshots[subscription.id]?.nodes?.firstOrNull()?.name
            ?: return@combine null
        Target(subscription.id, nodeName)
    }.distinctUntilChanged()

    /** 由页面调用，重复调用无副作用。 */
    fun ensureStarted() {
        if (!started.compareAndSet(false, true)) return

        scope.launch {
            // 立刻一次 + 之后每 HeartbeatMs 一次；target 一变（换节点 / 刚启动）就马上补测。
            val heartbeat = flow {
                while (isActive) {
                    emit(Unit)
                    delay(HeartbeatMs)
                }
            }
            combine(target, heartbeat) { current, _ -> current }.collect { current ->
                current ?: return@collect
                val subscription = subscriptions.items.value
                    .firstOrNull { it.id == current.subscriptionId } ?: return@collect
                proxies.measure(subscription, current.nodeName)
            }
        }
    }

    companion object {
        /**
         * 心跳间隔。
         *
         * 30 秒：延迟是"线路此刻的状态"，变得不快；再勤只是多几次握手。而一次握手只要
         * 几十毫秒，用户从别的页面切回来时看到的多半就是最新的数。
         */
        private const val HeartbeatMs = 30_000L

        @Volatile
        private var instance: ActiveNodeWatcher? = null

        fun instance(context: Context): ActiveNodeWatcher =
            instance ?: synchronized(this) {
                instance ?: ActiveNodeWatcher(
                    proxies = ProxyRepository.instance(context),
                    subscriptions = SubscriptionRepository.instance(context),
                    tunnel = TunnelRepository.instance(context),
                ).also { instance = it }
            }
    }
}
