package com.liomix.virgo.feature.home

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liomix.virgo.common.rememberShaker
import com.liomix.virgo.component.rememberToast
import com.liomix.virgo.designsystem.Haptic

/**
 * 首页的入口：状态、事件、以及"VPN 授权窗"这一件只有 Activity 能做的事。
 *
 * [rememberLauncherForActivityResult] 已经绑在当前 Activity 上，所以
 * `VpnService.prepare` 给的那个 Intent 直接扔进来就能弹系统授权框 —— 不需要把 Context
 * 传进 ViewModel，也不需要在这里碰任何 VpnService 的类型。
 */
@Composable
fun HomeRoute(viewModel: HomeViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val toast = rememberToast()
    // 换模式的那一下震动：与代理页同一个手感，放在接线层 —— ViewModel 不必知道有触感这回事。
    val shaker = rememberShaker()

    val consent = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        viewModel.onConsentResult(result.resultCode == Activity.RESULT_OK)
    }

    // 两条一次性通道：一条弹授权，一条说一句话。
    LaunchedEffect(viewModel) {
        viewModel.consent.collect { intent -> consent.launch(intent) }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message -> toast(message) }
    }

    HomeScreen(
        state = state,
        onToggleRunning = viewModel::toggle,
        onChangeMode = { mode ->
            shaker.shake(Haptic.Soft)
            viewModel.changeMode(mode)
        },
    )
}
