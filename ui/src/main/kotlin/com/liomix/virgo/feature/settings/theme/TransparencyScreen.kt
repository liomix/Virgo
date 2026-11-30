package com.liomix.virgo.feature.settings.theme

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Appearance
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.settings.component.ProgressBar
import com.liomix.virgo.layout.BaseScreenList
import com.liomix.virgo.shell.TopBar
import kotlin.math.roundToInt

/**
 * 组件透明度：设置页的二级页面。
 *
 * 两根滑杆，各管一层玻璃 —— 卡片与导航栏。分成两行而不是一根「全局浓度」：
 * 这两层的底色本来就不同（卡片浮在页面上、导航栏压在内容上），它们能各透各的。
 *
 * 与 [AppearanceScreen] 一样不持有状态，只读 [LocalAppearance] 并提交改动。
 * 顶栏由本页自己放进 `header` 插槽。
 */
@Composable
fun TransparencyScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = LocalAppearance.current
    val appearance = state.appearance

    BaseScreenList(
        modifier = modifier,
        header = { TopBar(title = "组件透明度", onBackClick = onBackClick) },
    ) {
        item {
            Card {
                TransparencyRow(
                    label = "卡片",
                    alpha = appearance.cardAlpha,
                    onChange = { alpha -> state.update { it.copy(cardAlpha = alpha) } },
                )
                TransparencyRow(
                    label = "导航栏",
                    alpha = appearance.barAlpha,
                    onChange = { alpha -> state.update { it.copy(barAlpha = alpha) } },
                )
            }
        }
    }
}

/**
 * 一行透明度。
 *
 * 界面上的「透明度」与状态里存的「不透明度」互为倒数，换算只发生在这里 ——
 * 渲染侧一律按 alpha 取值，不需要各自再反一次。
 */
@Composable
private fun TransparencyRow(
    label: String,
    alpha: Float,
    onChange: (Float) -> Unit,
) {
    val transparency = 1f - alpha
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        ProgressBar(
            value = transparency,
            onValueChange = { onChange(1f - it) },
            label = "${(transparency * 100).roundToInt()}%",
            valueRange = 0f..Appearance.MaxTransparency,
            contentDescription = label,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun TransparencyScreenPreview() {
    VirgoTheme {
        TransparencyScreen(onBackClick = {})
    }
}
