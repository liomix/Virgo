package com.liomix.virgo.feature.settings.component

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space

/**
 * 一张带标题的设置分区卡。
 *
 * 标题在卡**里面**、左上角：卡片就是这一组的容器。标题若浮在卡上方，就得自己对齐卡片的
 * 圆角与内边距，换个设备、换个字号就歪一格；放进卡里，位置由卡本身决定。
 *
 * 内边距只在卡上给一次（横向 [Space.lg]）：每一行再各给一次的话，行与行之间的分隔线
 * 要么顶到卡片两边、要么得自己算缩进 —— 统一在卡上给，分隔线自然落在内容宽度上。
 *
 * @param title 分区名（主题 / 订阅 / 代理 / 系统）。行与行之间自己插 [SettingsDivider]。
 */
@Composable
fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.lg),
    ) {
        Text(
            text = title,
            // 与行标题同尺寸、不同字重：分区名不该比它管的内容大，但要比它们重，
            // 否则一组四行读下来，标题会被当成"第一行"。
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Space.sm))
        content()
    }
}

/**
 * 行与行之间的分隔线。
 *
 * 浓度压到一半：卡片本身是半透明的，线再实就会比卡片还抢眼 —— 分隔是提醒，不是装饰。
 */
@Composable
fun SettingsDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = SettingsDividerAlpha),
    )
}

private const val SettingsDividerAlpha = 0.5f
