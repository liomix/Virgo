package com.liomix.virgo.shell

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.layout.LocalBottomBarSpace
import com.liomix.virgo.navigation.Routes
import com.liomix.virgo.page.home.HomeScreen
import com.liomix.virgo.page.node.NodeScreen
import com.liomix.virgo.page.settings.SettingsScreen

/** 底栏占位：胶囊高度 + 上下留白，页面按这个值给内容让位。 */
private val BottomBarSpace = Dimens.navBarHeight + Space.lg

/**
 * 应用外壳：NavHost + 悬浮底栏。
 *
 * 只有这一层知道"有哪些 tab、怎么切"；页面不知道自己在第几个 tab 里。
 */
@Composable
fun AppShell() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    val isTopLevel = currentRoute in Routes.topLevel

    val items = remember {
        listOf(
            VirgoNavItem(Routes.HOME, Icons.Default.Home, "主页"),
            VirgoNavItem(Routes.NODE, Icons.Default.List, "节点"),
            VirgoNavItem(Routes.SETTINGS, Icons.Default.Settings, "设置"),
        )
    }

    CompositionLocalProvider(
        // 二级页面不显示底栏，所以只有顶级页面需要给底部留白。
        LocalBottomBarSpace provides if (isTopLevel) BottomBarSpace else 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
            ) {
                composable(Routes.HOME) { HomeScreen() }
                composable(Routes.NODE) { NodeScreen() }
                composable(Routes.SETTINGS) { SettingsScreen() }
            }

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
                    selectedRoute = currentRoute,
                    onSelect = { route ->
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                // 切 tab 不是压栈：回到起始页并保存/恢复各自的滚动位置。
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                )
            }
        }
    }
}
