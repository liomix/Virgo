package com.liomix.virgo.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liomix.virgo.component.VirgoTopBar

/**
 * 页面外壳：顶栏 + 内容区。
 *
 * 刻意不用 Scaffold：底栏由 NavHost 统一提供，页面再用 Scaffold 会重复算 insets。
 */
@Composable
fun ScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        VirgoTopBar(title = title, subtitle = subtitle, actions = actions)
        content()
    }
}
