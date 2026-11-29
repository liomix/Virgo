package com.liomix.virgo.feature.settings

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun toggleLaunchOnBoot() {
        _uiState.update { it.copy(launchOnBoot = !it.launchOnBoot) }
        // TODO(service): 写入偏好并注册开机广播
    }

    fun toggleAutoUpdate() {
        _uiState.update { it.copy(autoUpdateSubscription = !it.autoUpdateSubscription) }
        // TODO(service): 写入偏好并调度更新任务
    }
}
