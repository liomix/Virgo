package com.liomix.virgo.feature.subscription.data

import androidx.compose.runtime.Immutable

/**
 * 一条订阅。
 *
 * [url] 是它的唯一来源：远程订阅指向一个地址，本地导入指向一个 `content://` 文件。
 * 用量与到期时间不落在订阅本身上，而是每次拉取后填进来的 [traffic] —— 它们会变，
 * 而「这条订阅是什么」不会变。
 *
 * [error] 记的是**最近一次**更新的失败原因：订阅地址过期、网络不通都会体现在这里。
 * 有它才敢让卡片保持上一次拿到的数字 —— 否则一失败就得把用量抹掉，用户以为是清零了。
 */
@Immutable
data class Subscription(
    val id: String,
    val name: String,
    val url: String,
    val source: Source,
    val addedAt: Long,
    /** 最近一次拉到的用量；`null` = 还没拿到，或这根本不是一个会返回用量的地址。 */
    val traffic: Traffic? = null,
    /** 最近一次更新失败的原因；成功后清空。 */
    val error: String? = null,
    /** 最近一次成功更新的时刻；`0` 表示从没成功过。 */
    val updatedAt: Long = 0L,
    /** 自动更新间隔（小时）；`0` = 从不自动更新。 */
    val autoUpdateHours: Int = 0,
    /** 覆写的 User-Agent；`null` = 用客户端的默认 UA。 */
    val userAgent: String? = null,
) {
    /** 从哪进来的。只影响「要不要去拉用量」和卡片上那枚小标。 */
    enum class Source { File, Url, Qr }
}

/**
 * 一条订阅的流量与期限。
 *
 * 单位是**字节**和**秒**，与订阅协议（`subscription-userinfo` 响应头）一致 ——
 * 换算成人话是卡片的事，不是数据的事。
 */
@Immutable
data class Traffic(
    val used: Long,
    val total: Long,
    /** 到期时刻（秒）；`0` = 长期有效。 */
    val expireAt: Long,
) {
    val remaining: Long get() = (total - used).coerceAtLeast(0L)

    /** 有没有配额。`total == 0` 的订阅是「不限量」，不是「没流量」。 */
    val hasQuota: Boolean get() = total > 0

    val isExpired: Boolean get() = expireAt > 0 && expireAt * 1000L < System.currentTimeMillis()
}
