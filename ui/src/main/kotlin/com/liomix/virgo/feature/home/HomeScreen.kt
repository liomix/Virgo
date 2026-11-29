package com.liomix.virgo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Card
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.home.component.StartButton
import com.liomix.virgo.layout.BaseScreenList

/**
 * 首页：一颗启动键 + 它此刻的状态。
 *
 * ## 为什么这一页几乎什么都不放
 *
 * 打开应用要做的第一件事是"连上"，不是读数据。所以整页只回答两个问题：**现在通不通**、
 * **按哪里**。转发记录、速率这些是"连上之后才关心"的东西，放在下面，连上了再看。
 *
 * 纯 UI：没有 `remember`、没有 ViewModel，所有输入都来自参数 —— 预览和测试不需要装配。
 *
 * @param state 运行状态
 * @param onToggleRunning 按下电源键：运行中就停止，否则启动
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleRunning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(modifier = modifier) {
        item {
            Card(
                // 上下比左右松：这一张的主角是那颗圆钮，四周要留得住空。
                contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.xxl),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    StartButton(
                        running = state.running,
                        busy = state.starting,
                        onToggle = onToggleRunning,
                    )

                    Spacer(Modifier.height(Space.lg))
                    Text(
                        text = when {
                            // 已经跑起来时先报"运行中"：启动协程可能还差几百毫秒才收尾，
                            // 那几百毫秒里不该写着"正在启动"。
                            state.running -> "运行中"
                            state.starting -> "正在启动…"
                            else -> "已停止"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        text = when {
                            state.running -> "正在接管系统流量"
                            state.starting -> "正在准备配置与授权"
                            else -> "流量直连，未开启代理"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        item {
            EmptyState(
                title = "还没有转发记录",
                hint = "启动代理后，这里会显示实时流量",
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeScreenPreview() {
    VirgoTheme { HomeScreen(state = HomeUiState(running = true), onToggleRunning = {}) }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeScreenStoppedPreview() {
    VirgoTheme { HomeScreen(state = HomeUiState(running = false), onToggleRunning = {}) }
}
