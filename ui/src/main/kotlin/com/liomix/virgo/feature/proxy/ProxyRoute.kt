package com.liomix.virgo.feature.proxy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * 代理页的接线层：状态来自 ViewModel，动作装一份交给页面。
 *
 * 动作要 `remember` 住：里面是方法引用，每次重组新建一份，页面里拿它当 key 的手势与
 * effect 都会跟着重启（订阅页踩过这个坑）。
 */
@Composable
fun ProxyRoute(viewModel: ProxyViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val actions = remember(viewModel) {
        ProxyActions(
            changeMode = viewModel::changeMode,
            changeSort = viewModel::changeSort,
            selectNode = viewModel::selectNode,
            reload = viewModel::reload,
            testDelays = viewModel::testDelays,
            refresh = viewModel::refresh,
        )
    }

    ProxyScreen(state = state, actions = actions)
}
