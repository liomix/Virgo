package com.liomix.virgo.feature.subscription

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liomix.virgo.component.rememberToast

/**
 * 订阅页的接线层：状态来自 ViewModel，一次性消息交给轻提示。
 *
 * 「导入失败」「二维码里不是地址」这类话说完就该消失，所以走 [SubscriptionViewModel.messages]
 * 这条一次性通道，而不是塞进 UiState。Toast 的宿主在外壳，页面只管说。
 */
@Composable
fun SubscriptionRoute(viewModel: SubscriptionViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = rememberToast()

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> toast(message) }
    }

    SubscriptionScreen(
        state = state,
        onImportUrl = viewModel::importUrl,
        onImportFile = viewModel::importFile,
        onImportQr = viewModel::importQr,
        onMove = viewModel::move,
    )
}
