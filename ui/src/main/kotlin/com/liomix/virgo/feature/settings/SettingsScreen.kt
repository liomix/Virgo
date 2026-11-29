package com.liomix.virgo.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Card
import com.liomix.virgo.component.Switch
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.layout.BaseScreenList

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onToggleLaunchOnBoot: () -> Unit,
    onToggleAutoUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(title = "设置", modifier = modifier) {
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
            onToggleLaunchOnBoot = {},
            onToggleAutoUpdate = {},
        )
    }
}
