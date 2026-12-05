package com.liomix.virgo.feature.settings.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.liomix.virgo.component.Switch
import com.liomix.virgo.designsystem.Space

/**
 * 通往二级页面的一行：标题 + 说明 + 右箭头，整行可点。
 *
 * 箭头就是「这一行会翻页」的承诺 —— 所以只有真的能往下走的行才有它（见 [ToggleRow]）。
 *
 * 竖向留白给到 [Space.md]：两行字加上它，一行大约 68dp，手指按得准，也不至于让一张卡
 * 只能装两行。横向留白由卡片给（见 [SettingsSection]），涟漪因此停在内容宽度上。
 */
@Composable
fun EntryRow(
    title: String,
    summary: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            // 圆角裁在点击区上：可点范围就是这一行本身。
            .clip(MaterialTheme.shapes.small)
            // 不要涟漪：设置页是一屏静止的条目，点一下弹一层灰底反而像"选中了什么"。
            // 反馈由页面跳转本身给（翻页 / 开关拨片），这里只保留可点。
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }, onClick = onClick)
            .padding(vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(title, summary, Modifier.weight(1f))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 就地拨动的一行：标题 + 说明 + 右侧开关。
 *
 * 手势握在**行**上（`toggleable`），开关自己只是画出来的那块（`onCheckedChange = null`）：
 * 一行里真正该按的是「这一行」，不是那枚 52dp 的胶囊。开关那边也正为此留了
 * `interactionSource` 入口 —— 按在行的任何位置，拨片都会「张开」。
 */
@Composable
fun ToggleRow(
    title: String,
    summary: String,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .toggleable(
                value = checked,
                role = Role.Switch,
                interactionSource = source,
                // 不要涟漪（与翻页行一致）：按下去的反馈由拨片的「张开」给出。
                indication = null,
                onValueChange = { onToggle() },
            )
            .padding(vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowText(title, summary, Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = null,
            interactionSource = source,
        )
    }
}

/** 两种行共用的左半边：一行标题 + 一行说明。 */
@Composable
private fun RowText(title: String, summary: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
