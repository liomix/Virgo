package com.liomix.virgo.data.model

import androidx.compose.runtime.Immutable

/**
 * 一条订阅的流量与期限。
 *
 * 单位是**字节**和**秒**，与订阅协议（`subscription-userinfo` 响应头）一致 ——
 * 换算成人话是界面的事，不是数据的事。改成「人类可读」再往上传，就再也算不出比例了。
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
