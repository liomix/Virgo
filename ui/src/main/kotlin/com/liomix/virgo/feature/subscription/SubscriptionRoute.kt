package com.liomix.virgo.feature.subscription

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SubscriptionRoute(viewModel: SubscriptionViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SubscriptionScreen(state = state, onAddSubscription = viewModel::addSubscription)
}
