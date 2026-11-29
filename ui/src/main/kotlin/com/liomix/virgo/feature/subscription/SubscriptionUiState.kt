package com.liomix.virgo.feature.subscription

import androidx.compose.runtime.Immutable
import com.liomix.virgo.feature.subscription.data.Subscription

/**
 * 订阅页状态。
 *
 * 只有两样：列表本身，和「正在导入」。用量、期限、错误都挂在每一条订阅上 ——
 * 它们是一张卡自己的事，不该摊平成页面的字段。
 */
@Immutable
data class SubscriptionUiState(
    val items: List<Subscription> = emptyList(),
    /** 导入中：弹窗已关、列表还没变；用来决定要不要给一点「正在处理」的反馈。 */
    val importing: Boolean = false,
)
