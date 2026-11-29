package com.liomix.virgo.feature.subscription

import androidx.compose.runtime.Immutable
import com.liomix.virgo.feature.subscription.data.Subscription

/**
 * 订阅页状态。
 *
 * 三样：列表、正在导入、正在刷新哪几条。用量与期限都挂在每一条订阅上 ——
 * 它们是一张卡自己的事，不该摊平成页面的字段。
 */
@Immutable
data class SubscriptionUiState(
    val items: List<Subscription> = emptyList(),
    /** 导入中：弹窗已关、列表还没变；用来决定要不要给一点「正在处理」的反馈。 */
    val importing: Boolean = false,
    /**
     * 正在刷新的条目 id。
     *
     * 按条目记而不是一个全局布尔：用户可以先后点两张卡的刷新，两张卡各自转各自的 ——
     * 一个全局开关会让两张卡同时转，第二张明明没在请求。
     */
    val refreshing: Set<String> = emptySet(),
    /**
     * 正在「下拉刷新全部」。与 [refreshing] 分开：那个是某一条的刷新图标在转，
     * 这个是页面顶部那颗指示器在转；两者不同时出现，也不互相顶替。
     */
    val refreshingAll: Boolean = false,
)
