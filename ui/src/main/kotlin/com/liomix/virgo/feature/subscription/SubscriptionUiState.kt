package com.liomix.virgo.feature.subscription

import androidx.compose.runtime.Immutable

/** 订阅页状态：订阅条目（名称 / 剩余流量 / 到期时间都在接服务层后补上）。 */
@Immutable
data class SubscriptionUiState(
    val subscriptions: List<String> = emptyList(),
)
