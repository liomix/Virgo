package com.liomix.virgo.feature.subscription.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * 订阅页的服务层：一份有序列表 + 三个导入入口 + 一次「去问服务端要用量」。
 *
 * ## 为什么它不在 ViewModel 里
 *
 * ViewModel 会跟着配置变化、页面进出被重建，而这份列表要活得更久、还要落盘。
 * 分开之后，ViewModel 只做「把界面上的动作翻译成对这里的调用」，换一套界面它也不用改。
 *
 * 状态用 [StateFlow] 暴露**不可变列表**：界面拿到的永远是一个完整快照，
 * 不会看到「删了一个但索引还没退」的中间态。
 *
 * ## 只在需要时联网
 *
 * 导入本地文件不联网（本地没有 `subscription-userinfo` 可问）；导入链接、扫码之后才去拉一次。
 * 拉失败不算导入失败 —— 订阅照样进列表，卡片上标一句原因，下次刷新再试。
 *
 * @param context 只用 `applicationContext`：它比任何页面都活得久
 */
class SubscriptionRepository(context: Context) {

    private val context = context.applicationContext
    private val store = SubscriptionStore(this.context)

    private val _items = MutableStateFlow(store.load())
    val items: StateFlow<List<Subscription>> = _items.asStateFlow()

    /** 串行化写入：拖拽与导入可能同时发生，交错写会把列表顺序弄乱。 */
    private val writeLock = Mutex()

    /**
     * 导入一条订阅。
     *
     * @param url 订阅地址，或本地文件的 `content://` 地址
     * @param source 从哪进来的，决定要不要立刻去拉用量
     * @param name 已知的显示名（本地文件用文件名）；`null` 时按地址推一个
     * @return 新加的那条；地址已存在时返回已有的那条（不重复添加）
     */
    suspend fun import(
        url: String,
        source: Subscription.Source,
        name: String? = null,
    ): Subscription? {
        val address = url.trim()
        if (address.isEmpty()) return null

        val created = writeLock.withLock {
            val existing = _items.value.firstOrNull { it.url == address }
            if (existing != null) return@withLock null

            val entry = Subscription(
                id = UUID.randomUUID().toString(),
                name = name?.trim()?.takeIf { it.isNotEmpty() } ?: defaultName(address),
                url = address,
                source = source,
                addedAt = System.currentTimeMillis(),
            )
            persist(_items.value + entry)
            entry
        }

        // 本地文件没有用量可问，别的都去问一次。
        val target = created ?: return _items.value.firstOrNull { it.url == address }
        if (source != Subscription.Source.File) refresh(target.id)
        return target
    }

    /** 从一个 `content://` 文件导入。名字取文件名，取不到就用地址尾巴。 */
    suspend fun importFile(uri: Uri): Subscription? = import(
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
     * 去服务端问一次用量。
     *
     * 失败时保留上一次的数字，只把原因记在 `error` 上 —— 清空数字会让用户以为套餐归零了。
     */
    suspend fun refresh(id: String) {
        val target = _items.value.firstOrNull { it.id == id } ?: return
        if (target.source == Subscription.Source.File) return

        val result = runCatching { fetch(target.url) }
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
    }

    private suspend fun persist(items: List<Subscription>) {
        _items.value = items
        withContext(Dispatchers.IO) { store.save(items) }
    }

    private suspend fun fetch(address: String): FetchResult = withContext(Dispatchers.IO) {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = TimeoutMs
        connection.readTimeout = TimeoutMs
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", UserAgent)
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

    private sealed interface FetchResult {
        data class Success(val title: String?, val traffic: Traffic?) : FetchResult
        data class Failure(val reason: String) : FetchResult
    }

    private companion object {
        const val TimeoutMs = 8_000
        const val UserAgent = "Virgo/1.0 (Android)"
    }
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

private fun Throwable.readableMessage(): String = when (this) {
    is java.net.SocketTimeoutException -> "连接超时"
    is java.net.UnknownHostException -> "域名解析失败"
    is java.net.ConnectException -> "连不上服务器"
    is javax.net.ssl.SSLException -> "证书校验失败"
    else -> message?.take(40) ?: "更新失败"
}
