package com.liomix.virgo.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.shell.TopBar
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space

/**
 * 页面环境：外壳量出来的、页面需要知道的那几个值。
 *
 * 只有外壳知道「底栏占了多高、系统手势区有多厚」，页面不该各自去查一遍 ——
 * 各自查就会各自算错（有的漏掉底栏、有的重复加系统栏）。这里统一算一次，
 * 需要用到的地方从 [LocalScreenChrome] 读。
 */
@Immutable
data class ScreenChrome(
    /** 内容区底部被占掉的高度：底栏 + 系统导航区。 */
    val bottomInset: Dp,
)

val LocalScreenChrome = staticCompositionLocalOf { ScreenChrome(bottomInset = 0.dp) }

/**
 * 底栏占位高度，由 [com.liomix.virgo.shell.AppShell] 提供。
 *
 * 页面不需要知道"那是一条导航栏"，只需要知道"底下被占了多少"。
 * 二级页面没有底栏时传 [0.dp]，内容自然铺到底。
 */
val LocalBottomBarSpace = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * 所有页面的唯一外壳。三件事都只在这里做一次：
 *
 * 1. **WindowInsets**：顶部交给 [VirgoTopBar]（它自己吃掉状态栏），底部把
 *    「系统导航区 + 底栏占位」合成一个值并**从内容区扣掉**，横屏挖孔则在两侧留出。
 *    页面不再写任何 `statusBarsPadding` / `navigationBarsPadding`。
 * 2. **全局状态分发**：把上面算出来的 [ScreenChrome] 通过 CompositionLocal 下发，
 *    页面内的浮层（FAB、悬浮按钮）对齐同一条基线，不必层层传参。
 * 3. **全局背景与底色**：默认铺主题 `background`；需要渐变/图片背景时传 [backgroundBrush]，
 *    由外壳统一铺满，页面自己不用再设底色。
 *
 * 内容区是一个 [BoxScope]：列表页用 [BaseScreenList]，表单、详情等自由布局直接用它。
 *
 * @param title 顶栏标题
 * @param subtitle 顶栏副标题（小字），可为空
 * @param actions 顶栏右侧动作区
 * @param backgroundBrush 全局背景；`null` 表示用主题纯色底
 */
@Composable
fun BaseScreenLayout(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    backgroundBrush: Brush? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    // 两个 inset 只在这里各读一次：系统导航区（手势条）+ 外壳提供的底栏占位。
    val navigationBarHeight = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val bottomInset = navigationBarHeight + LocalBottomBarSpace.current

    val backgroundModifier = if (backgroundBrush != null) {
        Modifier.background(backgroundBrush)
    } else {
        Modifier.background(MaterialTheme.colorScheme.background)
    }

    CompositionLocalProvider(LocalScreenChrome provides ScreenChrome(bottomInset)) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .then(backgroundModifier)
                // 横屏挖孔/侧边手势区：纵向交给顶栏与底部留白，横向归这里。
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
                ),
        ) {
            TopBar(
                title = title,
                subtitle = subtitle,
                actions = actions,
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                // 故意**不**在这里扣掉底栏高度：内容要能从悬浮底栏下面滚过去，
                // 玻璃才有东西可模糊。让位交给内容自己（列表用 contentPadding 兜底）。
                content()
            }
        }
    }
}

/**
 * 列表页外壳：一列卡片的页面都用它。
 *
 * 与 [BaseScreenLayout] 同一个实现，只是把内容区换成 `LazyColumn` 并给定统一间距，
 * 避免每个页面各写一遍 `contentPadding` / `Arrangement`。
 */
@Composable
fun BaseScreenList(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    backgroundBrush: Brush? = null,
    content: LazyListScope.() -> Unit,
) {
    BaseScreenLayout(
        title = title,
        modifier = modifier,
        subtitle = subtitle,
        actions = actions,
        backgroundBrush = backgroundBrush,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = Space.sm,
                // 最后一项要能滚到悬浮底栏之上，所以底部留白 = 底栏占位 + 一点余量。
                bottom = LocalScreenChrome.current.bottomInset + Space.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
            content = content,
        )
    }
}
