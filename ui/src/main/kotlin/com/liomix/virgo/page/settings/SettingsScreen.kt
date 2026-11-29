package com.liomix.virgo.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.component.SectionHeader
import com.liomix.virgo.component.SettingRow
import com.liomix.virgo.component.VirgoCard
import com.liomix.virgo.layout.GroupDivider
import com.liomix.virgo.layout.ListPage
import com.liomix.virgo.layout.SettingsGroup

/**
 * 我的：本地账户卡 + 设置分组。
 *
 * 全部为本地/离线设定，不涉及账号体系 —— 代理工具不该有登录。
 */
@Composable
fun SettingsScreen() {
    ListPage(title = "设置") {
        item {
            VirgoCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "V",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.width(Space.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "本地模式",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "无账号 · 数据只留在本机",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item { SectionHeader("网络") }

        item {
            SettingsGroup {
                SettingRow(
                    title = "网络设置",
                    summary = "TUN、DNS、分流",
                    leadingIcon = Icons.Default.Settings,
                    onClick = {},
                )
                GroupDivider()
                SettingRow(
                    title = "访问控制",
                    summary = "选择哪些应用走代理",
                    leadingIcon = Icons.Default.Lock,
                    onClick = {},
                )
                GroupDivider()
                SettingRow(
                    title = "覆写",
                    summary = "按需修改内核配置项",
                    leadingIcon = Icons.Default.Edit,
                    onClick = {},
                )
            }
        }

        item { SectionHeader("其他") }

        item {
            SettingsGroup {
                SettingRow(
                    title = "日志",
                    summary = "查看运行日志",
                    leadingIcon = Icons.Default.Info,
                    onClick = {},
                )
                GroupDivider()
                SettingRow(
                    title = "关于",
                    summary = "v0.1.0 · 骨架版",
                    leadingIcon = Icons.Default.Info,
                    onClick = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun SettingsScreenPreview() {
    VirgoTheme { SettingsScreen() }
}
