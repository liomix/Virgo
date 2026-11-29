package com.liomix.virgo.feature.subscription

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

    // 进页面补一次：间隔已到的订阅在后台静默更新，用户看到的数字不会停在几天前。
    LaunchedEffect(viewModel) {
        viewModel.refreshStale()
    }

    // 七个动作在这里装一次并记住：里面是方法引用，每次重组新建一份会把手势、effect
    // 的 key 全部换掉，正在拖动的卡片会当场停下。
    val actions = remember(viewModel) {
        SubscriptionActions(
            importUrl = viewModel::importUrl,
            importFile = viewModel::importFile,
            importQr = viewModel::importQr,
            move = viewModel::move,
            save = viewModel::update,
            delete = viewModel::remove,
            refresh = viewModel::refresh,
        )
    }

    SubscriptionScreen(state = state, actions = actions)
}
