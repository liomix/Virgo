package com.liomix.virgo.data.model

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
    /** 覆写的 User-Agent；`null` = 用客户端的默认 UA。 */
    val userAgent: String? = null,
    /**
     * 当前选中的节点名。
     *
     * 存在订阅上而不是单独一张表：一个订阅只有一份"用哪个节点"，它是这条订阅的配置，
     * 与 [name]、[userAgent] 一样会跟着条目落盘。内核接进来之后，这个字段就是
     * `patchSelector` 的目标；现在先由界面写、由界面读。
     */
    val selectedNode: String? = null,
) {
    /** 从哪进来的。只影响「要不要去拉用量」和卡片上那枚小标。 */
    enum class Source { File, Url, Qr }
}
