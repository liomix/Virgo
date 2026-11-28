package com.liomix.virgo.designsystem

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * 原始色板 —— **private**，只在本文件可见。
 *
 * 单模块工程里 `internal` 等于"整个 UI 都能看见"，规则会退化成靠自觉；
 * 用 `private` 把它锁在文件内，页面只能从 `MaterialTheme.colorScheme`
 * 或 `VirgoTheme.colors` 取色，换主题时才不会有一半颜色没跟上。
 */
private object Palette {
    val White = Color(0xFFFFFFFF)

    val Ink = Color(0xFF1A1B21)
    val InkMuted = Color(0xFF45464F)
    val Surface = Color(0xFFFBF8FF)
    val SurfaceDim = Color(0xFFEFEDF4)
    val SurfaceDark = Color(0xFF121318)
    val SurfaceDarkDim = Color(0xFF1B1C22)
    val InkDark = Color(0xFFE3E1E9)
    val InkMutedDark = Color(0xFFC6C5D0)

    val Primary = Color(0xFF3B4CCA)
    val PrimaryContainer = Color(0xFFDDE1FF)
    val OnPrimaryContainer = Color(0xFF00105C)
    val PrimaryDark = Color(0xFFB9C3FF)
    val PrimaryContainerDark = Color(0xFF2338A0)

    val Tertiary = Color(0xFF00696E)
    val TertiaryContainer = Color(0xFF9CF1F6)
    val TertiaryDark = Color(0xFF80D4DA)

    val Green = Color(0xFF1B873F)
    val GreenDark = Color(0xFF4ADE80)
    val Amber = Color(0xFFB26A00)
    val AmberDark = Color(0xFFFFB95C)
    val Red = Color(0xFFBA1A1A)
    val RedDark = Color(0xFFFFB4AB)
    val Blue = Color(0xFF2563EB)
    val BlueDark = Color(0xFF8AB4FF)
    val Violet = Color(0xFF7C3AED)
    val VioletDark = Color(0xFFC4A7FF)
}

val VirgoLightColorScheme = lightColorScheme(
    primary = Palette.Primary,
    onPrimary = Palette.White,
    primaryContainer = Palette.PrimaryContainer,
    onPrimaryContainer = Palette.OnPrimaryContainer,
    secondary = Color(0xFF5B5D72),
    onSecondary = Palette.White,
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Palette.Tertiary,
    onTertiary = Palette.White,
    tertiaryContainer = Palette.TertiaryContainer,
    onTertiaryContainer = Color(0xFF002022),
    error = Palette.Red,
    onError = Palette.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Palette.Surface,
    onBackground = Palette.Ink,
    surface = Palette.Surface,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFE2E1EC),
    onSurfaceVariant = Palette.InkMuted,
    surfaceContainerLowest = Palette.White,
    surfaceContainerLow = Color(0xFFF5F3FA),
    surfaceContainer = Palette.SurfaceDim,
    surfaceContainerHigh = Color(0xFFE9E7EF),
    surfaceContainerHighest = Color(0xFFE4E2EA),
    outline = Color(0xFF767680),
    outlineVariant = Color(0xFFC6C5D0),
    inverseSurface = Color(0xFF2F3036),
    inverseOnSurface = Color(0xFFF1F0F7),
    inversePrimary = Palette.PrimaryDark,
    scrim = Color(0xFF000000),
)

val VirgoDarkColorScheme = darkColorScheme(
    primary = Palette.PrimaryDark,
    onPrimary = Color(0xFF08218A),
    primaryContainer = Palette.PrimaryContainerDark,
    onPrimaryContainer = Color(0xFFDDE1FF),
    secondary = Color(0xFFC4C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF434659),
    onSecondaryContainer = Color(0xFFE0E1F9),
    tertiary = Palette.TertiaryDark,
    onTertiary = Color(0xFF003639),
    tertiaryContainer = Color(0xFF004F53),
    onTertiaryContainer = Palette.TertiaryContainer,
    error = Palette.RedDark,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Palette.SurfaceDark,
    onBackground = Palette.InkDark,
    surface = Palette.SurfaceDark,
    onSurface = Palette.InkDark,
    surfaceVariant = Color(0xFF45464F),
    onSurfaceVariant = Palette.InkMutedDark,
    surfaceContainerLowest = Color(0xFF0D0E12),
    surfaceContainerLow = Color(0xFF16171C),
    surfaceContainer = Palette.SurfaceDarkDim,
    surfaceContainerHigh = Color(0xFF22232A),
    surfaceContainerHighest = Color(0xFF2C2D35),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF45464F),
    inverseSurface = Color(0xFFE3E1E9),
    inverseOnSurface = Color(0xFF2F3036),
    inversePrimary = Palette.Primary,
    scrim = Color(0xFF000000),
)

/**
 * Material 语义色之外的业务语义色：运行态、流量方向、警示。
 * 页面通过 `VirgoTheme.colors` 读取，避免各处硬编码颜色。
 */
@Immutable
data class VirgoSemanticColors(
    val running: Color,
    val runningSoft: Color,
    val stopped: Color,
    val stoppedSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val download: Color,
    val upload: Color,
)

internal val LightSemanticColors = VirgoSemanticColors(
    running = Palette.Green,
    runningSoft = Color(0xFFD8F5E3),
    stopped = Palette.InkMuted,
    stoppedSoft = Color(0xFFE7E5EE),
    warning = Palette.Amber,
    warningSoft = Color(0xFFFFEBC7),
    download = Palette.Blue,
    upload = Palette.Violet,
)

internal val DarkSemanticColors = VirgoSemanticColors(
    running = Palette.GreenDark,
    runningSoft = Color(0xFF12351F),
    stopped = Palette.InkMutedDark,
    stoppedSoft = Color(0xFF2C2D35),
    warning = Palette.AmberDark,
    warningSoft = Color(0xFF3A2A0C),
    download = Palette.BlueDark,
    upload = Palette.VioletDark,
)
