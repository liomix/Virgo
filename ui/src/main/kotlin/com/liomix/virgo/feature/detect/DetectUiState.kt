package com.liomix.virgo.feature.detect

import androidx.compose.runtime.Immutable

/** 检测页状态：最近一次的结果条目。 */
@Immutable
data class DetectUiState(
    val results: List<String> = emptyList(),
)
