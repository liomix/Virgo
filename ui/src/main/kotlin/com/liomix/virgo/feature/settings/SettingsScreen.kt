package com.liomix.virgo.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Card
import com.liomix.virgo.component.Switch
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.layout.BaseScreenList
import com.liomix.virgo.navigation.SecondaryPage

/**
 * 设置页。
 *
 * 三张卡：一个「进去改」的入口（主题，由二级页面承担）、一组「就地拨」的开关、一条版本信息。
 * 入口整行可点，开关只认右侧那块 —— 两种形态不混在同一张卡里，手指就不用猜哪里能点。
 *
 * 二级页面的入口**就在这一行登记**：这一页自己知道往下走能到哪儿，外壳不必认识「主题」这个名字。
 * 顶级页面不设顶栏：身份由底栏表达，再顶一行「设置」只是把同一件事说了两遍。
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onOpenSecondary: (SecondaryPage) -> Unit,
    onToggleLaunchOnBoot: () -> Unit,
    onToggleAutoUpdate: () -> Unit,
    onToggleStripNodePrefix: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(modifier = modifier) {
        item {
            Card {
                EntryRow(
                    title = "主题",
                    summary = "深浅色与外观模式",
                    onClick = { onOpenSecondary(SecondaryPage.Theme) },
                )
            }
        }

        item {
            Card {
                SettingSwitch(
                    title = "开机自动启动",
                    summary = "系统启动后自动拉起代理",
                    checked = state.launchOnBoot,
                    onToggle = onToggleLaunchOnBoot,
                )
                Spacer(Modifier.height(Space.lg))
                SettingSwitch(
                    title = "自动更新订阅",
                    summary = "每天检查一次订阅变更",
                    checked = state.autoUpdateSubscription,
                    onToggle = onToggleAutoUpdate,
                )
                Spacer(Modifier.height(Space.lg))
                SettingSwitch(
                    title = "节点前缀过滤",
                    summary = "隐藏节点名里中文字符之前的部分（国旗、机场缩写）",
                    checked = state.stripNodePrefix,
                    onToggle = onToggleStripNodePrefix,
                )
            }
        }

        item {
            Card {
                Text(
                    text = "Virgo",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Space.xs))
                Text(
                    text = "v0.1.0 · 骨架版",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** 通往二级页面的一行：标题 + 说明 + 右箭头，整行可点。 */
@Composable
private fun EntryRow(
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 圆角裁在点击区域上：涟漪才是卡片内的一整块，而不是一个直角矩形。
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = Space.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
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
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 页面内的开关行：只在本页复用两次，不下沉到全局组件库。 */
@Composable
private fun SettingSwitch(
    title: String,
    summary: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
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
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun SettingsScreenPreview() {
    VirgoTheme {
        SettingsScreen(
            state = SettingsUiState(launchOnBoot = true),
            onOpenSecondary = {},
            onToggleLaunchOnBoot = {},
            onToggleAutoUpdate = {},
            onToggleStripNodePrefix = {},
        )
    }
}
