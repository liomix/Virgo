package com.liomix.virgo.shell

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.layout.LocalBottomBarSpace
import com.liomix.virgo.navigation.HomeRoute
import com.liomix.virgo.navigation.LocalNavigator
import com.liomix.virgo.navigation.NodeRoute
import com.liomix.virgo.navigation.SettingsRoute
import com.liomix.virgo.navigation.rememberVirgoNavigator
import com.liomix.virgo.navigation.topLevelRoutes
import com.liomix.virgo.page.home.HomeScreen
import com.liomix.virgo.page.node.NodeScreen
import com.liomix.virgo.page.settings.SettingsScreen

/** 底栏占位：胶囊高度 + 上下留白，页面按这个值给内容让位。 */
private val BottomBarSpace = Dimens.navBarHeight + Space.lg

/**
 * 应用外壳：Navigation 3 的 NavDisplay + 悬浮底栏。
 *
 * 只有这一层知道"有哪些 tab、怎么切"；页面不知道自己在第几个 tab 里。
 */
@Composable
fun AppShell() {
    val navigator = rememberVirgoNavigator()
    val activity = LocalActivity.current

    val currentTopLevel = navigator.currentTopLevel
    val isTopLevel = navigator.current in topLevelRoutes

    val items = remember {
        listOf(
            VirgoNavItem(HomeRoute, Icons.Default.Home, "主页"),
            VirgoNavItem(NodeRoute, Icons.Default.List, "节点"),
            VirgoNavItem(SettingsRoute, Icons.Default.Settings, "设置"),
        )
    }

    // 装饰链顺序：状态最外层（页面状态跟着 entry 走），ViewModelStore 次之。
    // 两者都是 @Composable，必须在组合期取，不能塞进 remember 的 lambda 里。
    val saveableStateDecorator = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
    val viewModelStoreDecorator = rememberViewModelStoreNavEntryDecorator<NavKey>()
    val decorators = remember(saveableStateDecorator, viewModelStoreDecorator) {
        listOf(saveableStateDecorator, viewModelStoreDecorator)
    }

    val entryProvider = remember {
        entryProvider {
            entry<HomeRoute> { HomeScreen() }
            entry<NodeRoute> { NodeScreen() }
            entry<SettingsRoute> { SettingsScreen() }
        }
    }

    CompositionLocalProvider(
        LocalNavigator provides navigator,
        // 二级页面不显示底栏，所以只有顶级页面需要给底部留白。
        LocalBottomBarSpace provides if (isTopLevel) BottomBarSpace else 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            NavDisplay(
                backStack = navigator.stack,
                onBack = {
                    if (!navigator.goBack()) {
                        activity?.finish()
                    }
                },
                entryProvider = entryProvider,
                entryDecorators = decorators,
            )

            AnimatedVisibility(
                visible = isTopLevel,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = Space.lg, vertical = Space.sm),
            ) {
                VirgoNavigationBar(
                    items = items,
                    selectedKey = currentTopLevel,
                    onSelect = { navigator.selectTopLevel(it) },
                )
            }
        }
    }
}
