package com.liomix.virgo.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.settings.component.EntryRow
import com.liomix.virgo.feature.settings.component.SettingsDivider
import com.liomix.virgo.feature.settings.component.SettingsSection
import com.liomix.virgo.feature.settings.component.ToggleRow
import com.liomix.virgo.layout.BaseScreenList
import com.liomix.virgo.navigation.SecondaryPage

/**
 * 设置页。
 *
 * 四组，一组一张卡：**主题**（两个入口）、**订阅**、**代理**、**系统**（各一个开关）。
 * 分组不是排版偏好，是这一页的检索方式 —— 「我要关掉开机自启」先在脑子里定位到「系统」，
 * 而不是从头扫一遍所有开关。
 *
 * ## 什么时候有箭头
 *
 * 只有真的会翻页的那一行才有 `>`（见 [EntryRow]）。开关行没有箭头，因为它按下去的变化
 * 就在原地发生 —— 有没有箭头，就是「点下去会离开这一页吗」这个问题的答案。
 *
 * 二级页面的入口**就在这一行登记**：这一页自己知道往下走能到哪儿，外壳不必认识「主题色」这个名字。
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
            SettingsSection(title = "主题") {
                EntryRow(
                    title = "主题色与背景",
                    summary = "色相、深浅，以及页面底色",
                    onClick = { onOpenSecondary(SecondaryPage.Appearance) },
                )
                SettingsDivider()
                EntryRow(
                    title = "组件透明度",
                    summary = "卡片与导航栏有多透",
                    onClick = { onOpenSecondary(SecondaryPage.Transparency) },
                )
            }
        }

        item {
            SettingsSection(title = "订阅") {
                ToggleRow(
                    title = "自动更新订阅",
                    summary = "每天检查一次订阅变更",
                    checked = state.autoUpdateSubscription,
                    onToggle = onToggleAutoUpdate,
                )
            }
        }

        item {
            SettingsSection(title = "代理") {
                ToggleRow(
                    title = "节点前缀过滤",
                    summary = "隐藏节点名里中文字符之前的部分（国旗、机场缩写）",
                    checked = state.stripNodePrefix,
                    onToggle = onToggleStripNodePrefix,
                )
            }
        }

        item {
            SettingsSection(title = "系统") {
                ToggleRow(
                    title = "开机自动启动",
                    summary = "系统启动后自动拉起代理",
                    checked = state.launchOnBoot,
                    onToggle = onToggleLaunchOnBoot,
                )
            }
        }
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
