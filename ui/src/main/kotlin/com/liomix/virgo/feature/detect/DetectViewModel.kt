package com.liomix.virgo.feature.detect

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DetectViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DetectUiState())
    val uiState: StateFlow<DetectUiState> = _uiState.asStateFlow()

    /** 跑一次连通性/延迟检测。 */
    fun runCheck() {
        // TODO(service): 调内核测速，把结果写进 uiState.results
    }
}
