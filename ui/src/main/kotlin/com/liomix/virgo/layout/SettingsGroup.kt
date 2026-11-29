package com.liomix.virgo.layout

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.component.VirgoCard

/**
 * 设置分组卡片：一组 SettingRow 装在一张卡里，行间用 [GroupDivider] 分隔。
 *
 * 不做"自动插入分隔线"是因为最后一行不该有线，靠调用方显式控制比在框架里猜索引更可靠。
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    VirgoCard(
        modifier = modifier,
        contentPadding = PaddingValues(vertical = Space.xs),
        content = content,
    )
}

/**
 * 分组内的分隔线：左侧让出图标位，与文字起始位置对齐。
 */
@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(
            start = Space.lg + 32.dp + Space.md,
            end = Space.lg,
        ),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}
