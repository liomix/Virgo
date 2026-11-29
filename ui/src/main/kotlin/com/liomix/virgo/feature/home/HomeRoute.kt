package com.liomix.virgo.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * 首页的入口：只做"拿状态、接事件、转给 Screen"。
 *
 * 把这一层单独拆出来的理由很具体 —— [HomeScreen] 因此保持纯函数，能直接 Preview、
 * 能在测试里喂任意状态；而 ViewModel 的创建、生命周期收集都留在这里。
 */
@Composable
fun HomeRoute(viewModel: HomeViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeScreen(
        state = state,
        onToggleRunning = viewModel::toggleRunning,
    )
}
