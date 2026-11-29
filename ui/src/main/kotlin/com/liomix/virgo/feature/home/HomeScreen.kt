package com.liomix.virgo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.home.component.StartButton
import com.liomix.virgo.layout.BaseScreenLayout

/**
 * 首页：屏幕正中一颗启动键，下面两行是它此刻的状态。
 *
 * ## 为什么整页只有这一组东西
 *
 * 打开应用要做的第一件事是"连上"，不是读数据。所以这里不排卡片，也不放"开机自启"这类
 * 开关（它们属于设置）；更不在按钮下面垫一段"转发记录"的占位 —— 那会把这颗键顶到屏幕
 * 上面去。一屏一件事，重心才真的落在正中。
 *
 * 纯 UI：没有 `remember`、没有 ViewModel，所有输入都来自参数 —— 预览和测试不需要装配。
 *
 * @param state 运行状态
 * @param onToggleRunning 按下主按钮：运行中就停止，否则启动
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onToggleRunning: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenLayout(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.screenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            // 整组垂直居中：按钮落在正中，两行字紧贴它下面。
            verticalArrangement = Arrangement.Center,
        ) {
            StartButton(
                running = state.running,
                busy = state.starting,
                onToggle = onToggleRunning,
            )

            Spacer(Modifier.height(Space.xl))
            Text(
                text = when {
                    // 已经跑起来时先报"运行中"：启动协程可能还差几百毫秒才收尾。
                    state.running -> "运行中"
                    state.starting -> "正在启动…"
                    else -> "已停止"
                },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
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
