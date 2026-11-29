package com.liomix.virgo.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Card
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.Switch
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.layout.BaseScreenList

/**
 * 首页：启停状态 + 接管开关 + 占位的转发记录。
 *
 * 纯 UI：没有 `remember`、没有 ViewModel，所有输入都来自参数 —— 这样预览和测试
 * 不需要任何装配。
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleRunning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(
        title = "首页",
        subtitle = "代理未接入，数据为占位",
        modifier = modifier,
    ) {
        item {
            Card {
                Text(
                    text = if (state.running) "运行中" else "已停止",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Space.xs))
                Text(
                    text = if (state.running) "正在接管系统流量" else "流量直连，未开启代理",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(Space.lg))
                Button(
                    onClick = onToggleRunning,
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(if (state.running) "停止" else "启动")
                }
            }
        }

        item {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "启动时自动接管",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "启动代理后立即切走系统流量",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = state.running, onCheckedChange = { onToggleRunning() })
                }
            }
        }

        item {
            EmptyState(
                title = "还没有转发记录",
                hint = "启动代理后，这里会显示实时流量",
                icon = Icons.Default.Info,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeScreenPreview() {
    VirgoTheme { HomeScreen(state = HomeUiState(running = true), onToggleRunning = {}) }
}
