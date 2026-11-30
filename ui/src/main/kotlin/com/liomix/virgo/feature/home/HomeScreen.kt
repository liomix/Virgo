package com.liomix.virgo.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.home.component.HomeNodeCard
import com.liomix.virgo.feature.home.component.StartButton
import com.liomix.virgo.feature.home.component.UsageCard
import com.liomix.virgo.layout.BaseScreenLayout
import com.liomix.virgo.model.TunnelMode

/**
 * 首页：两张卡说清"现在什么样"，一颗键决定"连不连"。
 *
 * ## 从上到下为什么是这个顺序
 *
 * 1. **节点卡**：走的是谁、多快、什么模式 —— 打开就要确认的那一行；
 * 2. **用量卡**：还剩多少 —— 一天只看一两次，放在节点下面正好；
 * 3. **启动键**：这一页唯一的动作，压在下方偏中的位置。
 *
 * 前两样是**读**，最后一样是**做**。中间留一段空白，就是把"看"和"动手"分开的那口气 ——
 * 卡片紧贴着按钮会把按钮读成第三张卡的一部分。
 *
 * ## 为什么按钮不贴着底边
 *
 * 它悬在离底边约三成的位置而不是压到底：下面是悬浮底栏，按钮再往下会和它挤在一起；
 * 而完全居中又会让上面的两张卡显得是被甩上去的。三分之一上、三分之一下，视线从卡片
 * 落到按钮时是顺的。
 *
 * 纯 UI：没有 `remember`、没有 ViewModel，所有输入都来自参数 —— 预览和测试不需要装配。
 *
 * @param state 运行状态、当前节点、用量、模式
 * @param onToggleRunning 按下主按钮：运行中就停止，否则启动
 * @param onChangeMode 在节点卡的「模式」下拉里选了另一档
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleRunning: () -> Unit,
    onChangeMode: (TunnelMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenLayout(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.screenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(Space.sm))

            // 没有订阅时这两张卡都不出现：那时候页面上只有"去导入"这一件事，
            // 钉两张空卡在那儿只会让人以为数据丢了。
            state.node?.let { node ->
                HomeNodeCard(
                    nodeName = node.name,
                    delay = node.delay,
                    mode = state.mode,
                    onChangeMode = onChangeMode,
                    speed = state.speed,
                )
                Spacer(Modifier.height(Space.sm))
            }

            state.usage?.let { usage ->
                UsageCard(
                    todayUsed = usage.todayUsed,
                    remaining = usage.remaining,
                    metered = usage.metered,
                )
            }

            Spacer(Modifier.weight(1f))

            StartButton(
                running = state.running,
                busy = state.starting,
                onToggle = onToggleRunning,
            )

            // 按钮下方这一段的权重：决定了它"悬在偏下"而不是"贴底"。
            Spacer(Modifier.weight(StartBottomWeight))
        }
    }
}

/**
 * 启动键下方留白的权重（上方是 1）。
 *
 * 0.45 ≈ 按钮落在剩余空间的 69% 处：离底栏还有一拳，又不至于整颗被顶到屏幕中间。
 */
private const val StartBottomWeight = 0.45f

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeScreenPreview() {
    VirgoTheme {
        HomeScreen(
            state = HomeUiState(
                running = true,
                mode = TunnelMode.Rule,
                node = HomeNodeInfo(name = "香港 01", delay = 10),
                usage = HomeUsage(todayUsed = 13L shl 27, remaining = 107L shl 30),
            ),
            onToggleRunning = {},
            onChangeMode = {},
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeScreenEmptyPreview() {
    VirgoTheme {
        HomeScreen(state = HomeUiState(), onToggleRunning = {}, onChangeMode = {})
    }
}
