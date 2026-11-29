package com.liomix.virgo.feature.settings

import androidx.compose.runtime.Immutable

/** 设置页状态。前两项还在等内核，[stripNodePrefix] 已经真正落盘（见 `UiPreferences`）。 */
@Immutable
data class SettingsUiState(
    val launchOnBoot: Boolean = false,
    val autoUpdateSubscription: Boolean = true,
    /** 节点名只留中文及其之后的部分：国旗、机场缩写一律不显示。 */
    val stripNodePrefix: Boolean = false,
)
