package com.liomix.virgo.feature.proxy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ProxyRoute(viewModel: ProxyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ProxyScreen(
        state = state,
        onImportConfig = viewModel::importConfig,
    )
}
