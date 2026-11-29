package com.liomix.virgo.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.liomix.virgo.navigation.SecondaryPage

/**
 * 设置页的接线层：状态交给 ViewModel，跳转交给外壳。
 *
 * [onOpenSecondary] 一路从外壳传下来，而不是让页面自己去开 —— 二级页面要盖住底栏，
 * 只有外壳盖得住；页面表达的只是「我要往下走一层」，走哪一层由它自己决定。
 */
@Composable
fun SettingsRoute(
    onOpenSecondary: (SecondaryPage) -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        state = state,
        onOpenSecondary = onOpenSecondary,
        onToggleLaunchOnBoot = viewModel::toggleLaunchOnBoot,
        onToggleAutoUpdate = viewModel::toggleAutoUpdate,
        onToggleStripNodePrefix = viewModel::toggleStripNodePrefix,
    )
}
