package com.liomix.virgo.page.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.model.TunnelMode
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.component.SectionHeader
import com.liomix.virgo.component.SegmentedRow
import com.liomix.virgo.component.SettingRow
import com.liomix.virgo.component.StatTile
import com.liomix.virgo.component.StatTileRow
import com.liomix.virgo.component.StatusCard
import com.liomix.virgo.layout.GroupDivider
import com.liomix.virgo.layout.ListPage
import com.liomix.virgo.layout.SettingsGroup

/**
 * 首页：状态 → 指标 → 模式 → 快捷入口。
 *
 * 页面只持有本地状态；接服务层时把 `remember` 换成 ViewModel 的 StateFlow 即可，
 * 组件调用一行不用改。
 */
@Composable
fun HomeScreen() {
    var running by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(TunnelMode.Rule) }

    ListPage(title = "首页", subtitle = "骨架阶段，数据为占位") {
        item {
            StatusCard(
                running = running,
                title = if (running) "运行中" else "已停止",
                subtitle = if (running) "正在接管系统流量" else "流量直连，未开启代理",
                actionLabel = if (running) "停止" else "启动",
                onAction = { running = !running },
            )
        }

        item {
            StatTileRow(modifier = Modifier.padding(top = Space.xs)) {
                StatTile(
                    label = "上行",
                    value = "0 B/s",
                    modifier = Modifier.weight(1f),
                    accent = VirgoTheme.colors.upload,
                )
                StatTile(
                    label = "下行",
                    value = "0 B/s",
                    modifier = Modifier.weight(1f),
                    accent = VirgoTheme.colors.download,
                )
                StatTile(
                    label = "已转发",
                    value = "0 B",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item { SectionHeader("模式") }

        item {
            SegmentedRow(
                options = TunnelMode.entries,
                selected = mode,
                onSelect = { mode = it },
            ) { it.label }
        }

        item { SectionHeader("快捷入口") }

        item {
            SettingsGroup {
                SettingRow(
                    title = "配置",
                    summary = "管理与切换订阅",
                    leadingIcon = Icons.Default.List,
                    onClick = {},
                )
                GroupDivider()
                SettingRow(
                    title = "日志",
                    summary = "查看内核实时输出",
                    leadingIcon = Icons.Default.Info,
                    onClick = {},
                )
                GroupDivider()
                SettingRow(
                    title = "设置",
                    leadingIcon = Icons.Default.Settings,
                    onClick = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeScreenPreview() {
    VirgoTheme { HomeScreen() }
}
