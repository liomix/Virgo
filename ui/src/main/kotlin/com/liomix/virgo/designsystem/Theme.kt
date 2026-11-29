package com.liomix.virgo.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

/**
 * 全局主题入口。页面只允许通过 `MaterialTheme` / `VirgoTheme.colors` 取色取字。
 *
 * 不启用 dynamic color：品牌色是设计的一部分，跟随壁纸会让截图和对比度都不可控 ——
 * 主题色由用户在设置里选（一个色相），而不是由壁纸决定。
 *
 * 这里只装配**视觉**：配色、字阶、形状。外观状态（[Appearance] 从哪儿来、改了怎么存）
 * 由 `VirgoApp` 持有并通过 `LocalAppearance` 下发 —— 主题入口拿到的只是一份值，
 * 它不需要、也不应该知道怎么改。
 *
 * @param appearance 当前外观（明暗 + 色相 + 两处玻璃浓度）；默认值让 `@Preview` 直接可用
 */
@Composable
fun VirgoTheme(
    appearance: Appearance = Appearance(),
    content: @Composable () -> Unit,
) {
    val dark = appearance.mode.isDark()

    // 配色只跟「色相 + 明暗」有关；调透明度不该让整套 colorScheme 重建。
    val colorScheme = remember(appearance.hue, dark) {
        virgoColorScheme(appearance.hue, dark)
    }
    val semanticColors = if (dark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VirgoTypography,
            shapes = VirgoShapes,
            content = content,
        )
    }
}

/**
 * 主题扩展：Material 语义之外的业务色（运行态、上下行流量、警示）。
 */
object VirgoTheme {
    val colors: VirgoSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSemanticColors.current
}

/** 把 [ThemeMode] 翻译成 [VirgoTheme] 需要的那个布尔值。 */
@Composable
fun ThemeMode.isDark(): Boolean = when (this) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}
