package com.liomix.virgo.feature.settings

import androidx.compose.runtime.Immutable

/** 设置页状态。接服务层后这些字段会来自持久化的偏好。 */
@Immutable
data class SettingsUiState(
    val launchOnBoot: Boolean = false,
    val autoUpdateSubscription: Boolean = true,
)
