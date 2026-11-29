package com.liomix.virgo.feature.detect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun DetectRoute(viewModel: DetectViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    DetectScreen(state = state, onRunCheck = viewModel::runCheck)
}
