package com.liomix.virgo.data.repository

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.net.Uri
import android.net.VpnService
import android.os.DeadObjectException
import android.os.IBinder
import com.liomix.virgo.common.compat.registerReceiverCompat
import com.liomix.virgo.common.compat.startForegroundServiceCompat
import com.liomix.virgo.common.constants.Authorities
import com.liomix.virgo.common.constants.Intents
import com.liomix.virgo.common.util.intent
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.model.TunnelMode
import com.liomix.virgo.service.RemoteService
import com.liomix.virgo.service.StatusProvider
import com.liomix.virgo.service.TunService
import com.liomix.virgo.service.model.Profile
import com.liomix.virgo.service.remote.IRemoteService
import com.liomix.virgo.service.remote.IProfileManager
import com.liomix.virgo.service.remote.unwrap
import com.liomix.virgo.service.util.pendingDir
import com.liomix.virgo.service.util.sendBroadcastSelf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID

/**
 * 启停隧道：把"这条订阅"变成后台进程的活动配置，然后拉起 / 收起 [TunService]。
 *
 * ## 为什么是直接连 Binder
 *
 * 新 UI 与旧 UI 跑在同一个 :main 进程里，后台逻辑全在 :background。启停这件事没有第二条
 * 路：要么走 IPC（[RemoteService]），要么发一个外部控制 Intent（那只够触发"用现有配置启停"，
 * 没法先换上我们要的那份配置）。旧 UI 的 `design` 模块也是直接连 service 的，这里沿用同一条。
 *
 * ## 启停为什么先换配置
 *
 * 用户在这个应用里的心智是"我在用这条订阅"。后台的"活动配置"是另一个概念（旧 UI 的
 * profile 列表）。不先把它切过去，按启动拉起的是上一条订阅 —— 界面写着 A，流量走 B。
 * 所以 [start] 的顺序是：**导入/激活配置 → 要 VPN 授权 → 拉起服务**。
 *
 * 配置按 `source`（订阅地址）去重：同一条订阅反复启停，只在第一次导入。改名不重新导入 ——
 * 名字是显示用的，地址才是配置的身份。
 *
 * ## 状态为什么听广播
 *
 * 隧道可能在别处被停掉：通知栏的停止、系统回收、内核自己退出。界面自己记一个 boolean
 * 迟早会和事实分叉。后台每次启停都会发 `ACTION_CLASH_STARTED/STOPPED`，[running] 只认它。
 */
class TunnelRepository private constructor(context: Context) {

    private val context = context.applicationContext
    private val subscriptions = SubscriptionRepository.Companion.instance(this.context)

    /** 首次读一次服务进程的"当前配置"，之后靠广播维护。 */
    private val _running = MutableStateFlow(false)

    /** 隧道此刻是否在跑。界面只读。 */
    val running: StateFlow<Boolean> = _running.asStateFlow()

    /** 仓库与进程同寿：查状态、等连接都不该跟着页面走。 */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _remote = MutableStateFlow<IRemoteService?>(null)
    private var binding = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder) {
            _remote.value = service.unwrap(IRemoteService::class)
            binding = false
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            _remote.value = null
            binding = false
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intents.ACTION_CLASH_STARTED -> _running.value = true
                Intents.ACTION_CLASH_STOPPED,
                Intents.ACTION_SERVICE_RECREATED,
                -> _running.value = false
            }
        }
    }

    init {
        // 注册在仓库这一层：它和进程同寿，不需要跟着某个页面进退。
        // 失败也不致命（比如权限被改过），最多是状态不自动刷新。
        runCatching {
            context.registerReceiverCompat(receiver, IntentFilter().apply {
                addAction(Intents.ACTION_CLASH_STARTED)
                addAction(Intents.ACTION_CLASH_STOPPED)
                addAction(Intents.ACTION_SERVICE_RECREATED)
            })
        }

        // 问后台有没有在跑是一次跨进程查询：放到 IO 上，别让首页的第一帧等它。
        // 初始化值先给"没跑"—— 真相几百毫秒后到，界面自己会变。
        scope.launch { _running.value = queryRunning() }
    }

    /**
     * 启动隧道。
     *
     * 返回 [TunnelStart.NeedsPermission] 时**什么都还没启动**：调用方要拿着那个 Intent 去
     * 要系统授权（`VpnService.prepare` 的弹窗只能由 Activity 发起），拿到结果后再调一次。
     * 第二次 [VpnService.prepare] 会返回 null，流程继续往下走。
     */
    suspend fun start(subscription: Subscription): TunnelStart {
        if (_running.value) return TunnelStart.Started

        runCatching { ensureActiveProfile(subscription) }
            .onFailure { return TunnelStart.Failed(it.readableMessage()) }

        VpnService.prepare(context)?.let { return TunnelStart.NeedsPermission(it) }

        runCatching { context.startForegroundServiceCompat(TunService::class.intent) }
            .onFailure { return TunnelStart.Failed(it.readableMessage()) }

        return TunnelStart.Started
    }

    /** 停止：发一条"请求关闭"，由内核自己走完收尾（拆 TUN、写日志、发广播）。 */
    fun stop() {
        context.sendBroadcastSelf(Intent(Intents.ACTION_CLASH_REQUEST_STOP))
    }

    /**
     * 把"用哪个节点"推给内核。
     *
     * ## 为什么必须推
     *
     * 以前 `selectNode` 只把选择写进订阅（本地），内核那边**一次都没被通知过** ——
     * 于是界面写着"香港"，流量实际走的还是配置里的默认节点（机场常把它设成某台落地机）。
     * 检测页之所以能看出"台湾"，是因为它查的是出口 IP，而出口 IP 只认内核。
     *
     * ## 为什么这段逻辑在后台
     *
     * 节点属于哪个组，只有内核知道（配置里 `proxy-groups` 的 `name`）。UI 模块连 core 的
     * 类型都看不到，也不该知道"代理组"这种东西 —— 它只会说"用这个节点"。
     * 找组、逐个 patch、把选择写进 Selection 表，全在 :background 里做。
     *
     * @return 内核是否接受了这次切换（接住就是即时生效，不用重连）
     */
    suspend fun applyNodeSelection(nodeName: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { remote().clash().selectNode(nodeName) }.getOrDefault(false)
    }

    /**
     * 把分流模式推给内核。
     *
     * 与选节点不同，模式改的是**配置**，所以后台会重载一次（几百毫秒）——
     * 这期间已有的连接不受影响，新连接按新模式走。
     *
     * @return 参数被接受、请求已发出
     */
    suspend fun applyMode(mode: TunnelMode): Boolean = withContext(Dispatchers.IO) {
        runCatching { remote().clash().setMode(mode.clashValue) }.getOrDefault(false)
    }

    /**
     * 让这条订阅成为后台的活动配置。
     *
     * 按 `source`（订阅地址 / `content://`）认配置：同一条订阅反复启停只在第一次导入，
     * 改名不重新导入 —— 名字是显示用的，地址才是配置的身份。
     *
     * 两种来源走两条路：
     * - 链接：交给后台去下载校验（`commit` 自己会拉）；
     * - 本地文件：后台的 File 型配置是从 `pending/<uuid>/config.yaml` 读的，而我们手上只有
     *   一个 `content://`。两个进程同一个 UID、同一个数据目录，所以直接把正文写进那个
     *   待提交目录再 `commit` —— 与旧 UI 用编辑器写配置是同一条路，只是写入方换成了我们。
     */
    private suspend fun ensureActiveProfile(subscription: Subscription) {
        val url = subscription.url
        val existing = withProfile { queryAll() }.firstOrNull { it.source == url }

        val uuid = existing?.uuid ?: run {
            val created = createProfile(subscription)
            try {
                withProfile { commit(created) }
            } catch (e: Exception) {
                // commit 失败就把这条半成品删掉，否则配置列表里会留下一条永远 imported = false 的空壳。
                runCatching { withProfile { delete(created) } }
                throw e
            }
            created
        }

        val profile = withProfile { queryByUUID(uuid) }
            ?: throw IllegalStateException("配置没能导入")

        if (!profile.imported) throw IllegalStateException("配置没能导入，检查订阅地址")
        if (!profile.active) withProfile { setActive(profile) }
    }

    /** 建一条待提交的配置；本地文件在这一步就把正文写进去。 */
    private suspend fun createProfile(subscription: Subscription): UUID {
        val local = subscription.source == Subscription.Source.File
        val type = if (local) Profile.Type.File else Profile.Type.Url

        val uuid = withProfile { create(type, subscription.name, subscription.url) }

        if (local) {
            runCatching {
                val config = subscriptions.readConfig(subscription)
                withContext(Dispatchers.IO) {
                    context.pendingDir.resolve(uuid.toString()).apply { mkdirs() }
                        .resolve(ConfigFileName)
                        .writeText(config)
                }
            }.onFailure { error ->
                runCatching { withProfile { delete(uuid) } }
                throw error
            }
        }

        return uuid
    }

    /**
     * 连一次后台，拿到 [IRemoteService]。
     *
     * `bindService(BIND_AUTO_CREATE)` 会把 :background 拉起来；连接是异步的，所以等
     * [IRemoteService] 落进 [_remote]。超时说明后台根本没起来（比如被系统禁用），
     * 与其无限等，不如给一句能看懂的话。
     */
    private suspend fun remote(): IRemoteService {
        _remote.value?.let { return it }
        bind()
        return try {
            withTimeout(RemoteTimeoutMs) { _remote.filterNotNull().first() }
        } catch (e: TimeoutCancellationException) {
            throw IllegalStateException("后台服务没有响应")
        }
    }

    private fun bind() {
        if (binding) return
        binding = true
        runCatching {
            context.bindService(RemoteService::class.intent, connection, Context.BIND_AUTO_CREATE)
        }.onFailure { binding = false }
    }

    /**
     * 跑一次 [IProfileManager] 上的调用。
     *
     * 后台进程被杀时 Binder 会抛 [DeadObjectException]：丢掉旧连接、重新 bind 再来一次。
     * 只重试一次 —— 第二次还死，说明不是偶发，再试也只是让用户多等几秒。
     */
    private suspend fun <T> withProfile(block: suspend IProfileManager.() -> T): T {
        var lastError: Throwable? = null
        repeat(2) {
            try {
                val client = withContext(Dispatchers.IO) { remote().profile() }
                return withContext(Dispatchers.IO) { client.block() }
            } catch (e: DeadObjectException) {
                lastError = e
                _remote.value = null
            }
        }
        throw lastError ?: IllegalStateException("后台服务不可用")
    }

    /** 后台进程里记着"当前跑的是哪份配置"；问得到就说明它在跑。 */
    private fun queryRunning(): Boolean = runCatching {
        context.contentResolver.call(
            Uri.Builder()
                .scheme("content")
                .authority(Authorities.STATUS_PROVIDER)
                .build(),
            StatusProvider.METHOD_CURRENT_PROFILE,
            null,
            null,
        ) != null
    }.getOrDefault(false)

    companion object {
        /** 等后台连上的上限。冷启动 :background 要起进程、初始化 Room 与内核，给足时间。 */
        private const val RemoteTimeoutMs = 10_000L

        /** 后台约定的配置文件名：待提交目录与已导入目录里都叫这个。 */
        private const val ConfigFileName = "config.yaml"

        @Volatile
        private var instance: TunnelRepository? = null

        fun instance(context: Context): TunnelRepository =
            instance ?: synchronized(this) {
                instance ?: TunnelRepository(context.applicationContext).also { instance = it }
            }
    }
}

/** 一次启动请求的结果。 */
sealed interface TunnelStart {
    /** 服务已经在启动，状态等广播推上来。 */
    data object Started : TunnelStart

    /** 需要用户授予 VPN 权限：拿这个 Intent 去 `startActivityForResult`，授权后再调一次 start。 */
    data class NeedsPermission(val intent: Intent) : TunnelStart

    /** 没启动起来。`message` 是可以直接给用户看的一句话。 */
    data class Failed(val message: String) : TunnelStart
}
