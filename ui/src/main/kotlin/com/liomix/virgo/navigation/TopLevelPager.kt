package com.liomix.virgo.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.LocalBackdropState
import com.liomix.virgo.component.captureBackdrop
import com.liomix.virgo.component.rememberBackdropState
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.feature.detect.DetectRoute
import com.liomix.virgo.feature.home.HomeRoute
import com.liomix.virgo.feature.proxy.ProxyRoute
import com.liomix.virgo.feature.settings.SettingsRoute
import com.liomix.virgo.feature.subscription.SubscriptionRoute
import com.liomix.virgo.layout.LocalBottomBarSpace
import com.liomix.virgo.shell.NavigationBar
import com.liomix.virgo.shell.NavigationBarDefaults
import kotlinx.coroutines.launch

/**
 * 顶级页面的容器：**横向 Pager + 悬浮毛玻璃底栏**。
 *
 * ## 为什么是 Pager 而不是 NavHost
 *
 * 五个顶级页面之间是平级、可来回横滑的关系，没有"进去/退出"的层级语义。
 * Pager 直接把这个语义画出来：手指拖到一半就停在两页之间，相邻页始终在场。
 * 底栏点击只是换一种驱动方式 —— 它是 `animateScrollToPage`，不是压栈。
 *
 * 二级页面（设置里的子页、详情页）真正出现时，再在 Pager 外面套一层 NavHost，
 * 把这里的 Pager 当作一个目的地。现在套就是空壳。
 *
 * ## 单一真源
 *
 * 页序、底栏顺序、选中项全部来自 [TopLevelDestination] 的枚举顺序，
 * 不存在"路由表改了但底栏没改"的可能。
 *
 * ## 返回键
 *
 * 不在首页时，返回先回首页；在首页才交给系统退出应用 —— 这是 tab 类应用的通行约定。
 */
@Composable
fun TopLevelPager() {
    val destinations = TopLevelDestination.entries
    val startIndex = TopLevelDestination.Start.ordinal
    val pagerState = rememberPagerState(initialPage = startIndex) { destinations.size }
    val scope = rememberCoroutineScope()

    // 整屏内容录一份，底栏的毛玻璃从里面取"背后的画面"。
    val backdrop = rememberBackdropState()

    CompositionLocalProvider(
        // 底栏常驻：每个顶级页面都要给它让位。
        LocalBottomBarSpace provides NavigationBarDefaults.BottomBarReserve,
        LocalBackdropState provides backdrop,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    // 采集必须早于底栏绘制：同一帧里先画 Pager，底栏才取得到当前画面。
                    .captureBackdrop(backdrop),
                // 预组一页：滑到一半时相邻页已经画好，手指下面不会露白。
                beyondViewportPageCount = 1,
            ) { page ->
                when (destinations[page]) {
                    TopLevelDestination.Detect -> DetectRoute()
                    TopLevelDestination.Subscription -> SubscriptionRoute()
                    TopLevelDestination.Home -> HomeRoute()
                    TopLevelDestination.Proxy -> ProxyRoute()
                    TopLevelDestination.Settings -> SettingsRoute()
                }
            }

            NavigationBar(
                items = remember { TopLevelDestination.tabBarItems() },
                selectedIndex = pagerState.currentPage,
                onSelect = { index ->
                    scope.launch { pagerState.animateScrollToPage(index) }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = Space.lg, vertical = Space.sm)
                    // 平板上不拉成一条长带。
                    .widthIn(max = 420.dp),
            )
        }
    }

    BackHandler(enabled = pagerState.currentPage != startIndex) {
        scope.launch { pagerState.animateScrollToPage(startIndex) }
    }
}
