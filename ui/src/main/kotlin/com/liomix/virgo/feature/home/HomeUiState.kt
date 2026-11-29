package com.liomix.virgo.feature.home

import androidx.compose.runtime.Immutable

/**
 * 首页的状态形状。
 *
 * 只有"代理是否运行"这一项 —— 骨架阶段的数据都来自本地。接服务层后这里会长出
 * 上行/下行速率、已转发总量、当前节点等字段，但**形状仍然只有这一处**。
 */
@Immutable
data class HomeUiState(
    val running: Boolean = false,
)
