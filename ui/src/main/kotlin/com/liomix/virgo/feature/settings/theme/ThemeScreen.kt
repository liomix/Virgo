package com.liomix.virgo.feature.settings.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Card
import com.liomix.virgo.component.HueSlider
import com.liomix.virgo.feature.settings.component.ProgressBar
import com.liomix.virgo.designsystem.Appearance
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.ThemeMode
import com.liomix.virgo.designsystem.defaultBackdrop
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.layout.BaseScreenList
import com.liomix.virgo.shell.TopBar
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 主题设置：设置页的二级页面。三张卡，从上到下就是「长什么样 → 什么底 → 有多透」。
 *
 * 页面**不持有**任何外观状态，只读 [LocalAppearance] 并提交改动 —— 换主题色改的是整棵树，
 * 状态必须活在它上面（见 `VirgoApp`）。所以这里没有 ViewModel：多一个持有者，
 * 就多一份和根状态对不上的可能。
 *
 * 顶栏由本页自己放进 `header` 插槽：布局层不认识顶栏，这一页要，别的顶级页面不要。
 */
@Composable
fun ThemeScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = LocalAppearance.current
    val appearance = state.appearance

    BaseScreenList(
        modifier = modifier,
        header = { TopBar(title = "主题", onBackClick = onBackClick) },
    ) {
        item {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("主题色")
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${appearance.hue.roundToInt()}°",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(Space.md))
                HueSlider(
                    hue = appearance.hue,
                    onHueChange = { hue -> state.update { it.copy(hue = hue) } },
                )

                Spacer(Modifier.height(Space.xl))
                SectionTitle("外观")
                Spacer(Modifier.height(Space.md))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(Space.sm),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        ModeOption(
                            text = mode.label,
                            selected = mode == appearance.mode,
                            onClick = { state.update { it.copy(mode = mode) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        item {
            Card {
                SectionTitle("背景")
                Spacer(Modifier.height(Space.md))
                // 目前只有「默认」一档：页面底色跟着主题色走（见 defaultBackdrop）。
                // 色板不是可点的 —— 只有一项时点它什么也不会变，那比不给点更让人迷惑。
                // 以后有了第二档壁纸，这一格就换成 selectableGroup + 若干个 BackgroundSwatch。
                BackgroundSwatch(
                    label = "默认",
                    selected = true,
                    brush = defaultBackdrop(),
                )
            }
        }

        item {
            Card {
                SectionTitle("透明度")
                Spacer(Modifier.height(Space.sm))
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

/**
 * 一块背景色板。
 *
 * 画的是**真的背景**（底色 + 主题色雾），而不是一个近似的纯色块 —— 预览与真身同一份，
 * 换色相时两边一起变，用户看到的就是选完会得到的。
 */
@Composable
private fun BackgroundSwatch(label: String, selected: Boolean, brush: Brush) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(width = BackgroundSwatchWidth, height = BackgroundSwatchHeight)
                .clip(shape)
                // 先纯色再色雾：刷子带透明度，只画它会把卡片自己的底色透上来。
                .background(scheme.background)
                .background(brush)
                .then(
                    if (selected) {
                        Modifier.border(BackgroundSwatchRing, scheme.primary, shape)
                    } else {
                        Modifier
                    },
                ),
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant,
        )
    }
}

/** 色板的尺寸：够看出是一块"底"，又不至于把一整张卡撑满。 */
private val BackgroundSwatchWidth = 72.dp
private val BackgroundSwatchHeight = 44.dp
private val BackgroundSwatchRing = 2.dp

/** 卡片内的小标题：比正文重一档，用来分隔同一张卡里的几组内容。 */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * 一个外观选项。
 *
 * 用 `selectable` 而不是 `clickable`：读屏会念出「已选中」，同组选项也要能被当作一组
 * 单选（[selectableGroup]）。视觉上只有底色与字色两种状态。
 */
@Composable
private fun ModeOption(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.selectable(
            selected = selected,
            onClick = onClick,
            role = Role.RadioButton,
        ),
        shape = MaterialTheme.shapes.small,
        color = if (selected) colors.primary else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimary else colors.onSurfaceVariant,
    ) {
        Box(
            modifier = Modifier.padding(vertical = Space.md),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** 选项名。文案属于页面，不放进设计系统的枚举里。 */
private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.System -> "跟随系统"
        ThemeMode.Light -> "浅色"
        ThemeMode.Dark -> "深色"
    }

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun ThemeScreenPreview() {
    VirgoTheme {
        ThemeScreen(onBackClick = {})
    }
}
