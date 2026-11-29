package com.liomix.virgo.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SettingsRoute(viewModel: SettingsViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        state = state,
        onToggleLaunchOnBoot = viewModel::toggleLaunchOnBoot,
        onToggleAutoUpdate = viewModel::toggleAutoUpdate,
    )
}
