package com.liomix.virgo.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

/**
 * 全局主题入口。页面只允许通过 `MaterialTheme` / `VirgoTheme.colors` 取色取字。
 *
 * 不启用 dynamic color：品牌色是设计的一部分，跟随壁纸会让截图和对比度都不可控。
 */
@Composable
fun VirgoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) VirgoDarkColorScheme else VirgoLightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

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
