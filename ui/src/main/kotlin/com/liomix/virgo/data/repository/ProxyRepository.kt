package com.liomix.virgo.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import com.liomix.virgo.data.config.ClashConfigParser
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

/**
 * 节点数据的服务层：一个订阅一份快照（节点清单 + 加载状态 + 测出来的延迟）。
 *
 * ## 为什么节点不从内核拿
 *
 * 节点清单本来在配置里（`proxies:`），内核只是把同一份配置读进去。新 UI 还没接服务层，
 * 与其把这一页挂在空函数上，不如直接把配置拉下来解析 —— 用户看到的是他自己订阅里的
 * 真节点，而不是一份"等接内核"的占位。
 *
 * 等内核接进来，只需要把 [nodesFrom] 换成 `Clash.queryGroup(...)`：快照的形状、缓存策略、
 * 界面对状态的处理都不用动。
 *
 * ## 延迟为什么是我们自己测
 *
 * 内核的 `healthCheck` 走的是走代理的真实请求，这里没有内核，只能做最接近的那一件事：
 * 对节点的 `server:port` 做一次 TCP 握手，量它花了多少毫秒。它测不到"这条线路能不能通"，
 * 但能测到"这个地址此刻连不连得上"，这正是排序要的那个数。
 *
 * 测出来的数只活在这个进程里：它不是配置的一部分，下次进来重新测即可。
 *
 * ## 为什么是单例
 *
 * 与 [SubscriptionRepository] 同一个理由：节点清单要活过页面的进出（切走再切回来不该
 * 重新下几兆配置），而且测速是在后台跑完的，页面走了也得有地方落结果。
 */
class ProxyRepository private constructor(context: Context) {

    private val subscriptions = SubscriptionRepository.instance(context)

    /** 仓库与进程同寿：节点没拉完、测速没跑完时页面退出，结果也该留下来。 */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _snapshots = MutableStateFlow<Map<String, ProxySnapshot>>(emptyMap())

    /** 按订阅 id 索引的快照。界面只读，写全在仓库里。 */
    val snapshots: StateFlow<Map<String, ProxySnapshot>> = _snapshots.asStateFlow()

    /**
     * 确保这个订阅的节点已经拿到。
     *
     * 有缓存就直接返回 —— 切订阅是常态，每次都下几兆配置太贵。地址变了则当作没缓存：
     * 那条订阅换了服务端，旧节点已经不代表它了。
     */
    fun ensureLoaded(subscription: Subscription) {
        val snapshot = _snapshots.value[subscription.id]
        if (snapshot != null && snapshot.sourceUrl == subscription.url) return
        load(subscription)
    }

    /** 用户主动要重读（错误页上的"重试"、以后的下拉刷新）。 */
    fun reload(subscription: Subscription) {
        load(subscription, force = true)
    }

    /**
     * 测一遍这个订阅里所有节点的延迟。
     *
     * 边测边写回：每测完一个就把那个数的位置填上，用户看着数字一个个出现，而不是等全部
     * 跑完才哗一下全变。并发有上限（[MaxConcurrentTests]），否则几百条同时握手，既慢又
     * 容易把手机的连接表打满。
     */
    fun testDelays(subscription: Subscription) {
        val snapshot = _snapshots.value[subscription.id] ?: return
        if (snapshot.testing != null) return

        val targets = snapshot.nodes.filter { it.server.isNotBlank() && it.port in 1..65535 }
        if (targets.isEmpty()) return

        scope.launch {
            update(subscription.id) { current ->
                (current ?: snapshot).copy(testing = TestProgress(0, targets.size))
            }

            val permits = Semaphore(MaxConcurrentTests)
            coroutineScope {
                targets.forEach { node ->
                    launch {
                        val delay = permits.withPermit { ping(node.server, node.port) }
                        update(subscription.id) { current ->
                            if (current == null) return@update ProxySnapshot()
                            val progress = current.testing
                            current.copy(
                                // 只往延迟表里写一条：节点清单本身（配置的事实）不动，
                                // 这样界面那侧可以一直复用同一份"排好序的节点"，不必每次测速都重排。
                                delays = if (delay == null) current.delays else current.delays + (node.name to delay),
                                testing = progress?.copy(done = progress.done + 1),
                            )
                        }
                    }
                }
            }

            update(subscription.id) { current -> current?.copy(testing = null) ?: snapshot }
        }
    }

    private fun load(subscription: Subscription, force: Boolean = false) {
        val snapshot = _snapshots.value[subscription.id]
        if (snapshot?.loading == true) return
        if (!force && snapshot?.sourceUrl == subscription.url) return

        val sameSource = snapshot?.sourceUrl == subscription.url

        scope.launch {
            update(subscription.id) { current ->
                (current ?: ProxySnapshot()).copy(
                    sourceUrl = subscription.url,
                    loading = true,
                    error = null,
                    // 换了地址就把旧节点清掉：新清单到之前，屏幕上不该还挂着上一份的节点。
                    nodes = if (sameSource) current?.nodes.orEmpty() else emptyList(),
                    testing = null,
                )
            }

            val result = runCatching { subscriptions.readConfig(subscription) }
                .mapCatching(::nodesFrom)

            update(subscription.id) { current ->
                val base = current ?: ProxySnapshot(sourceUrl = subscription.url)
                result.fold(
                    // 新配置的清单是另一批节点，旧的延迟已经对不上号，一并清掉。
                    onSuccess = { nodes ->
                        base.copy(nodes = nodes, delays = emptyMap(), loading = false, error = null)
                    },
                    // 同一个地址刷新失败时保留上一次的节点：那些节点不是错的，只是这次没读到。
                    onFailure = { error -> base.copy(loading = false, error = error.readableMessage()) },
                )
            }
        }
    }

    /**
     * 配置正文 → 节点清单。
     *
     * 三种"读到了但不是节点"的情况要分开说：地址回的是网页、节点在 proxy-providers 里、
     * 配置里本来就没有节点。它们都长得像"没有节点"，但用户能做的不一样（换地址 / 换机场
     * 的 Clash 订阅 / 换一条订阅）。
     */
    private fun nodesFrom(config: String): List<ProxyNode> {
        if (!config.contains("proxies:")) {
            if (config.contains("proxy-providers:")) {
                throw IllegalStateException("这个订阅的节点在 proxy-providers 里，配置里没有节点清单")
            }
            throw IllegalStateException("这个地址返回的不是 Clash 配置")
        }
        val nodes = ClashConfigParser.parseProxies(config)
        if (nodes.isEmpty()) throw IllegalStateException("配置里没有可用的节点")
        return nodes
    }

    /**
     * 只测一个节点，并把结果写回快照。
     *
     * 给"当前节点"用：整片节点要手动测（几百个握手不能自动跑），但正在用的那一颗值得
     * 一直有心跳 —— 首页与代理页显示的都是它。
     *
     * 测不到（超时 / 解析失败）时**不动**旧值：一次握手失败不等于这条线坏了，
     * 把数字抹成一条横线反而像"刚坏掉"。
     */
    suspend fun measure(subscription: Subscription, nodeName: String) {
        val snapshot = _snapshots.value[subscription.id] ?: return
        val node = snapshot.nodes.firstOrNull { it.name == nodeName } ?: return
        if (node.server.isBlank() || node.port !in 1..65535) return

        val delay = ping(node.server, node.port) ?: return
        update(subscription.id) { current ->
            (current ?: snapshot).copy(delays = current?.delays.orEmpty() + (node.name to delay))
        }
    }

    private fun update(id: String, transform: (ProxySnapshot?) -> ProxySnapshot) {
        _snapshots.update { snapshots -> snapshots + (id to transform(snapshots[id])) }
    }

    /** 一次 TCP 握手花了多少毫秒；连不上就是 `null`（超时、拒绝、域名解析失败都算）。 */
    private suspend fun ping(host: String, port: Int): Int? = withContext(Dispatchers.IO) {
        val startedAt = System.nanoTime()
        val connected = runCatching {
            Socket().use { socket ->
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(host, port), TestTimeoutMs)
            }
        }.isSuccess
        if (!connected) return@withContext null
        ((System.nanoTime() - startedAt) / 1_000_000L).toInt()
    }

    companion object {
        /** 同时握几个手：再多也不会更快，只会让每条都挤在超时边上。 */
        private const val MaxConcurrentTests = 8

        /** 单条握手的超时。连两秒还连不上，这个节点此刻就是用不了。 */
        private const val TestTimeoutMs = 2_000

        @Volatile
        private var instance: ProxyRepository? = null

        fun instance(context: Context): ProxyRepository =
            instance ?: synchronized(this) {
                instance ?: ProxyRepository(context.applicationContext).also { instance = it }
            }
    }
}

/**
 * 一个订阅的节点快照。
 *
 * [sourceUrl] 是"这份节点是从哪个地址读来的"：订阅被改过地址之后，缓存要据此失效 ——
 * 光看 id 会以为还是同一份配置。
 */
@Immutable
data class ProxySnapshot(
    val sourceUrl: String = "",
    /**
     * 配置里的节点，**不含延迟**。
     *
     * 与 [delays] 分开是为了让这份列表的引用在同一份配置下保持不变：界面据此缓存
     * "按名字排好的顺序"，测速过程中每条结果只改延迟表，不会让整张表重排一遍。
     */
    val nodes: List<ProxyNode> = emptyList(),
    /** 测出来的延迟，按节点名索引。测速时只有它在变。 */
    val delays: Map<String, Int> = emptyMap(),
    /** 正在读配置（首次加载或重读）。旧节点仍在 [nodes] 里，界面不必整片清空。 */
    val loading: Boolean = false,
    /** 上一次读取失败的原因；成功后清空。 */
    val error: String? = null,
    /** 正在测速的进度；`null` = 没在测。 */
    val testing: TestProgress? = null,
)

/** 测速进度：已经测完 [done] 条，一共 [total] 条。 */
@Immutable
data class TestProgress(val done: Int, val total: Int)
