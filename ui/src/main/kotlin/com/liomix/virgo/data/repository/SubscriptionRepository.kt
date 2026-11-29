package com.liomix.virgo.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.model.Traffic
import com.liomix.virgo.data.storage.SubscriptionStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * 订阅数据的服务层：一份有序列表 + 三个导入入口 + 一次「去问服务端要用量」。
 *
 * ## 为什么它是单例
 *
 * 订阅列表不是「订阅页的数据」，是**整个应用的**数据：以后的代理页要读当前订阅、
 * 流量详情要读用量。如果每个 ViewModel 各 new 一个，就会有两份独立的 `_items`——
 * 各自从磁盘加载一份快照、各自落盘，订阅页改的名字在代理页看不到，谁最后写盘谁赢。
 *
 * 单例之后 [items] 是进程内唯一的一份，谁读都是同一个快照。
 *
 * ## 为什么它不在 ViewModel 里
 *
 * ViewModel 会跟着配置变化、页面进出被重建，而这份列表要活得更久、还要落盘。
 *
 * 状态用 [StateFlow] 暴露**不可变列表**：界面拿到的永远是一个完整快照，
 * 不会看到「删了一个但索引还没退」的中间态。
 *
 * ## 只在需要时联网
 *
 * 导入本地文件不联网（本地没有 `subscription-userinfo` 可问）；导入链接、扫码之后才去拉一次。
 * 拉失败不算导入失败 —— 订阅照样进列表，卡片上标一句原因，下次刷新再试。
 */
class SubscriptionRepository private constructor(context: Context) {

    private val context = context.applicationContext
    private val storage = SubscriptionStorage(this.context)

    private val _items = MutableStateFlow(storage.load())
    val items: StateFlow<List<Subscription>> = _items.asStateFlow()

    /** 串行化写入：拖拽与导入可能同时发生，交错写会把列表顺序弄乱。 */
    private val writeLock = Mutex()

    /**
     * 导入一条订阅。
     *
     * @param url 订阅地址，或本地文件的 `content://` 地址
     * @param source 从哪进来的，决定要不要立刻去拉用量
     * @param name 已知的显示名（本地文件用文件名）；`null` 时按地址推一个
     * @param userAgent 覆写的 UA；`null` = 用默认 UA
     * @return 加进去了（[ImportOutcome.Added]）、已经在列表里（[ImportOutcome.Duplicate]）、
     *   或者地址是空的（[ImportOutcome.Invalid]）
     */
    suspend fun import(
        url: String,
        source: Subscription.Source,
        name: String? = null,
        userAgent: String? = null,
    ): ImportOutcome {
        val address = normalized(url)
        if (address.isEmpty()) return ImportOutcome.Invalid

        val created = writeLock.withLock {
            val existing = _items.value.firstOrNull { it.url == address }
            if (existing != null) return@withLock ImportOutcome.Duplicate(existing)

            val entry = Subscription(
                id = UUID.randomUUID().toString(),
                name = name?.trim()?.takeIf { it.isNotEmpty() } ?: defaultName(address),
                url = address,
                source = source,
                addedAt = System.currentTimeMillis(),
                userAgent = userAgent?.trim()?.takeIf { it.isNotEmpty() },
            )
            persist(_items.value + entry)
            ImportOutcome.Added(entry)
        }

        // 本地文件没有用量可问，别的都去问一次。
        val added = created as? ImportOutcome.Added ?: return created
        if (source != Subscription.Source.File) refresh(added.subscription.id)
        // 拉取的结果写在条目上，返回最新的那一份，调用方才能把「加进去了但更新失败」说清楚。
        return ImportOutcome.Added(
            _items.value.firstOrNull { it.id == added.subscription.id } ?: added.subscription,
        )
    }

    /** 从一个 `content://` 文件导入。名字取文件名，取不到就用地址尾巴。 */
    suspend fun importFile(uri: Uri): ImportOutcome = import(
        url = uri.toString(),
        source = Subscription.Source.File,
        name = displayNameOf(uri),
    )

    suspend fun move(from: Int, to: Int) {
        if (from == to) return
        writeLock.withLock {
            val list = _items.value
            if (from !in list.indices || to !in list.indices) return@withLock
            persist(list.toMutableList().apply { add(to, removeAt(from)) })
        }
    }

    suspend fun remove(id: String) {
        writeLock.withLock { persist(_items.value.filterNot { it.id == id }) }
    }

    /**
     * 改一条订阅。
     *
     * 名称留空就退回按地址推出来的那个 —— 用户清空名字的意思是「不自定义」，
     * 不是「这张卡不要标题」。
     *
     * 改完立刻拉一次：地址与 UA 都可能被改动，旧用量已经不能代表这条新订阅了。
     *
     * @return 存下去了没有。地址为空、或这条已经被删掉了，都是 `false`
     */
    suspend fun update(
        id: String,
        name: String,
        url: String,
        userAgent: String?,
    ): Boolean {
        val address = normalized(url)
        if (address.isEmpty()) return false

        val saved = writeLock.withLock {
            if (_items.value.none { it.id == id }) return@withLock false
            persist(
                _items.value.map { item ->
                    if (item.id != id) return@map item
                    item.copy(
                        name = name.trim().takeIf { it.isNotEmpty() } ?: defaultName(address),
                        url = address,
                        userAgent = userAgent?.trim()?.takeIf { it.isNotEmpty() },
                        // 地址换了，原来选中的节点名字多半就不存在了。留着它只会让新配置里
                        // 碰巧同名的那个节点"自己"被选中 —— 那不是用户选的。
                        selectedNode = if (address == item.url) item.selectedNode else null,
                    )
                },
            )
            true
        }
        if (saved) refresh(id)
        return saved
    }

    /**
     * 选中某个节点。
     *
     * 只动 [Subscription.selectedNode]：节点清单属于配置（每次拉订阅就有），
     * 而"用哪一个"是用户的选择，得跟条目一起落盘 —— 换个页面、重启一次都还在。
     *
     * 等内核接进来，这里要在写盘之后补一次 `patchSelector`；现在的选中只是数据层的，
     * 流量不会因此改道。
     */
    suspend fun selectNode(id: String, name: String) {
        writeLock.withLock {
            if (_items.value.none { it.id == id }) return@withLock
            persist(
                _items.value.map { item ->
                    if (item.id == id) item.copy(selectedNode = name) else item
                },
            )
        }
    }

    /**
     * 去服务端问一次用量。
     *
     * 失败时保留上一次的数字，只把原因记在 `error` 上 —— 清空数字会让用户以为套餐归零了。
     *
     * @return 更新后的条目；id 不存在时 `null`。调用方读它的 `error` 就知道这次成没成
     */
    suspend fun refresh(id: String): Subscription? {
        val target = _items.value.firstOrNull { it.id == id } ?: return null
        // 本地文件没有服务端可问，直接把它原样交回去。
        if (target.source == Subscription.Source.File) return target

        val result = runCatching { fetch(target.url, target.userAgent) }
            .getOrElse { FetchResult.Failure(it.readableMessage()) }

        writeLock.withLock {
            persist(
                _items.value.map { item ->
                    if (item.id != id) return@map item
                    when (result) {
                        is FetchResult.Success -> item.copy(
                            name = result.title ?: item.name,
                            traffic = result.traffic ?: item.traffic,
                            error = if (result.traffic == null) "服务端没有返回用量信息" else null,
                            updatedAt = System.currentTimeMillis(),
                        )

                        is FetchResult.Failure -> item.copy(error = result.reason)
                    }
                },
            )
        }
        return _items.value.firstOrNull { it.id == id }
    }

    /**
     * 把订阅的正文读下来 —— 也就是配置本身。
     *
     * 与 [refresh] 是两个目的：那个只读响应头（用量、名字），读完就断开；这个要整段正文，
     * 给配置解析用。所以它有单独的、长得多的超时和一条体积上限：机场的配置能到几兆，
     * 没上限地 `readBytes()` 会把内存一次吃掉。
     *
     * 本地导入的订阅走 `content://`：它在系统文件选择器那边，`OpenDocument` 给的授权是持久的。
     */
    suspend fun readConfig(subscription: Subscription): String = withContext(Dispatchers.IO) {
        if (subscription.url.startsWith(ContentScheme)) {
            val uri = Uri.parse(subscription.url)
            context.contentResolver.openInputStream(uri)?.use { it.readTextCapped() }
                ?: throw IllegalStateException("文件读不出来，可能已经被删了")
        } else {
            val connection = URL(subscription.url).openConnection() as HttpURLConnection
            connection.connectTimeout = ConfigTimeoutMs
            connection.readTimeout = ConfigTimeoutMs
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", subscription.userAgent ?: UserAgent)
            connection.setRequestProperty("Accept", "*/*")
            try {
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("服务端返回 $code")
                connection.inputStream.use { it.readTextCapped() }
            } finally {
                connection.disconnect()
            }
        }
    }

    private suspend fun persist(items: List<Subscription>) {
        _items.value = items
        withContext(Dispatchers.IO) { storage.save(items) }
    }

    private suspend fun fetch(address: String, userAgent: String?): FetchResult =
        withContext(Dispatchers.IO) {
            val connection = URL(address).openConnection() as HttpURLConnection
            connection.connectTimeout = TimeoutMs
            connection.readTimeout = TimeoutMs
            connection.instanceFollowRedirects = true
            // 有些机场按 UA 分线路，覆写必须真的发出去，否则这个设置只是个摆设。
            connection.setRequestProperty("User-Agent", userAgent ?: UserAgent)
            // 少数 CDN 把「没有 Accept 头」当成脚本请求直接 403。
            connection.setRequestProperty("Accept", "*/*")
            try {
                val code = connection.responseCode
                if (code !in 200..299) return@withContext FetchResult.Failure("服务端返回 $code")
                FetchResult.Success(
                    title = connection.getHeaderField("profile-title")?.decodeHeader(),
                    traffic = connection.getHeaderField("subscription-userinfo")?.let(::parseTraffic),
                )
            } finally {
                connection.disconnect()
            }
        }

    private fun displayNameOf(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }.getOrNull()

    private fun defaultName(address: String): String =
        runCatching { URL(address).host }.getOrNull()?.takeIf { it.isNotEmpty() }
            ?: address.substringAfterLast('/').takeIf { it.isNotEmpty() }
            ?: address

    /**
     * 补全协议头。
     *
     * 用户贴地址时经常省掉 `https://`（浏览器里本来也不显示）。`URL("a.com/x")` 会直接
     * 抛 MalformedURLException，用户看到的是「更新失败」，而地址本身是好的。
     * 已经有协议的一律不动 —— 包括 `content://` 这种本地文件的地址。
     */
    private fun normalized(address: String): String {
        val trimmed = address.trim()
        if (trimmed.isEmpty() || trimmed.contains("://")) return trimmed
        return "https://$trimmed"
    }

    private sealed interface FetchResult {
        data class Success(val title: String?, val traffic: Traffic?) : FetchResult
        data class Failure(val reason: String) : FetchResult
    }

    companion object {
        private const val TimeoutMs = 8_000

        /** 读配置的超时：整段正文要下完，比只读响应头宽松得多。 */
        private const val ConfigTimeoutMs = 15_000

        private const val ContentScheme = "content://"

        /**
         * 默认 UA。
         *
         * 不用自家名字：绝大多数机场按 UA 决定回哪一版配置，一个没见过的客户端会被
         * 当成浏览器，回一堆 HTML 或直接 403。这里沿用这个客户端系的标识 ——
         * 我们只读响应头，不解析正文，标识的作用只是「让它给」。
         */
        private const val UserAgent = "ClashMetaForAndroid/2.11.37"

        /**
         * 进程内唯一的一份。
         *
         * 双检锁而不是 `by lazy`：`lazy` 要挂在某个对象上，而这里需要 `Context`；
         * `by lazy` 的初始化块里拿不到调用方传进来的那个。可见性必须 `@Volatile`，
         * 否则另一个线程可能看到一个构造了一半的实例。
         */
        @Volatile
        private var instance: SubscriptionRepository? = null

        /** 取单例。第一次调用时用 [context] 的 application context 建。 */
        fun instance(context: Context): SubscriptionRepository =
            instance ?: synchronized(this) {
                instance ?: SubscriptionRepository(context.applicationContext).also { instance = it }
            }
    }
}

/**
 * 导入的结果。
 *
 * 三态而不是「成功返回对象、失败返回 null」：调用方要靠它决定提示哪一句。
 * 「已经在列表里」和「地址是空的」是两件事，用同一个 `null` 表示，就只能猜。
 */
sealed interface ImportOutcome {
    /** 新加进去了。`subscription.error` 非空表示加进去了但第一次拉取失败。 */
    data class Added(val subscription: Subscription) : ImportOutcome

    /** 这条地址已经在列表里，没有重复添加。 */
    data class Duplicate(val subscription: Subscription) : ImportOutcome

    /** 地址是空的（或只有空格）。 */
    data object Invalid : ImportOutcome
}

/**
 * 解析 `subscription-userinfo` 响应头。
 *
 * 形如 `upload=1024; download=2048; total=10240; expire=1735689600`，键名由订阅协议约定。
 * 缺 `total` 的订阅是「不限量」，缺 `expire` 的是「长期有效」—— 都算正常返回，
 * 所以只要头存在就往下解析，单项缺失按 0 处理。
 */
internal fun parseTraffic(header: String): Traffic? {
    var upload = 0L
    var download = 0L
    var total = 0L
    var expire = 0L
    var parsed = false

    header.split(';').forEach { part ->
        val pair = part.split('=', limit = 2)
        if (pair.size != 2) return@forEach
        val value = pair[1].trim().toLongOrNull() ?: return@forEach
        parsed = true
        when (pair[0].trim().lowercase()) {
            "upload" -> upload = value
            "download" -> download = value
            "total" -> total = value
            "expire" -> expire = value
        }
    }

    return if (parsed) Traffic(used = upload + download, total = total, expireAt = expire) else null
}

/**
 * `profile-title` 可能是明文，也可能是 `base64:` 前缀的 UTF-8 —— 两种写法机场都在用。
 * 解不出来就原样返回：宁可显示一串乱码，也不要让名字变成空。
 */
private fun String.decodeHeader(): String {
    val text = if (startsWith("base64:")) {
        runCatching {
            String(Base64.decode(removePrefix("base64:"), Base64.DEFAULT), Charsets.UTF_8)
        }.getOrNull() ?: this
    } else {
        this
    }
    return text.trim().takeIf { it.isNotEmpty() } ?: this
}

/**
 * 把失败翻译成一句人话。订阅与节点两处都读同一份地址，错误也该是同一套说法。
 */
internal fun Throwable.readableMessage(): String = when (this) {
    is java.net.MalformedURLException -> "地址格式不对"
    is java.net.SocketTimeoutException -> "连接超时"
    is java.net.UnknownHostException -> "域名解析失败"
    is java.net.ConnectException -> "连不上服务器"
    is javax.net.ssl.SSLException -> "证书校验失败"
    else -> message?.let { text ->
        // 明文被拦时系统原话是 "Cleartext HTTP traffic to x not permitted"，
        // 直译过来没人看得懂 —— 换成「该怎么办」。
        if (text.contains("Cleartext", ignoreCase = true)) {
            "该地址是 http，系统不允许明文流量"
        } else {
            text.take(40)
        }
    } ?: "更新失败"
}

/**
 * 读一段文本，超过 [MaxConfigBytes] 就停。
 *
 * 不用 `readBytes()`：那是"先整个吞进内存再判断"，配置畸形或地址回了一个大文件时，
 * 判断那一刻内存已经没了。这里是边读边数。
 */
private fun InputStream.readTextCapped(limit: Int = MaxConfigBytes): String {
    val buffer = ByteArrayOutputStream()
    val chunk = ByteArray(16 * 1024)
    while (true) {
        val read = read(chunk)
        if (read < 0) break
        buffer.write(chunk, 0, read)
        if (buffer.size() > limit) {
            throw IllegalStateException("配置超过 ${limit / 1024 / 1024}MB，读不了")
        }
    }
    return buffer.toString("UTF-8")
}

/** 配置体积上限：机场的完整配置能到几兆；再大就不该往内存里整段读了。 */
private const val MaxConfigBytes = 8 * 1024 * 1024
