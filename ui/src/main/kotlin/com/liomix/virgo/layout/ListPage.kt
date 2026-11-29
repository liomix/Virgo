package com.liomix.virgo.layout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space

/**
 * 滚动列表页模板：所有"一列卡片"的页面都走这里。
 *
 * 统一了四件事：左右 16dp 安全边距、卡片间距 8dp、底部留白、纵向排列。
 */
@Composable
fun ListPage(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    ScreenScaffold(title = title, modifier = modifier, subtitle = subtitle, actions = actions) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = Space.sm,
                bottom = Space.xxl + LocalBottomBarSpace.current,
            ),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
            content = content,
        )
    }
}
