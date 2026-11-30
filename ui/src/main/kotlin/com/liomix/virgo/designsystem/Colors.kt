package com.liomix.virgo.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * 主题色的取值方式：**一个 0..360 的色相**，不是几档手挑的配色。
 *
 * 这是 Astro-Liomix 的做法（`--hue` + `setHue`）：一个数决定整套强调色，
 * 用户拖到哪儿算哪儿，不做「先预设几种再让人挑」。
 *
 * 默认 165°：与那个项目的 `themeColor.hue` 同一个值（青绿）。
 */
const val DefaultHue = 165f

/**
 * 色相条的取样点：每 5° 一个，亮度与饱和度取的就是**主色那一档**。
 *
 * 重点是「选之前看到的就是选之后得到的」：条子上任何一点的颜色，与 [virgoColorScheme]
 * 在该色相下算出的 primary 是同一个函数值 —— 同一组 L / C、同一套色域映射。
 *
 * 5° 一跳：Compose 的横向渐变在停靠点之间按 sRGB 插值，间隔越小，条上任意一点
 * 与真正算出来的 primary 差得越少（30° 一跳在绿蓝之间既看得出接缝，也偏色）。
 */
fun hueSpectrum(dark: Boolean): List<Color> {
    val lightness = if (dark) DarkPrimaryLightness else LightPrimaryLightness
    val chroma = if (dark) DarkPrimaryChroma else LightPrimaryChroma
    return (0..360 step SpectrumStep).map { oklch(lightness, chroma, it.toFloat()) }
}

// 主色那一档：出处是 Astro-Liomix 的 `--primary`（浅色 0.70/0.14、深色 0.75/0.14）。
// 色相条与整套配色共用这两个数，两处因此永远不会走散。
private const val LightPrimaryLightness = 0.70f
private const val LightPrimaryChroma = 0.14f
private const val DarkPrimaryLightness = 0.75f
private const val DarkPrimaryChroma = 0.14f

private const val SpectrumStep = 5

/**
 * 按色相与明暗装配一整套 Material 配色。
 *
 * 明度阶梯照 Astro-Liomix 的全局变量搬过来：页面 0.95 / 0.16、卡片 0.90 / 0.24、
 * 正文 0.25 / 0.93 —— 都是感知均匀的 oklch 值，且中性（chroma 0）：大面积底色不跟色相走，
 * 一屏底色从冷灰变暖灰换不来任何「主题感」，只会把对比度全表重算一遍。
 *
 * 强调色分两档，取自同一个项目的按钮体系：
 * - [ColorScheme.primary] 是那档亮而饱和的强调色（浅 0.70 / 深 0.75），只铺在浅底上 ——
 *   指示点、进度条、彩色文字。压白字只有 2.5 的对比度，所以 [ColorScheme.onPrimary]
 *   取正文那一档深色（对比度 6.3）。
 * - [ColorScheme.primaryContainer] 是带一丁点色的容器（0.95 0.025），配
 *   [ColorScheme.onPrimaryContainer] 的彩色字（0.55 0.12）—— 那个项目里「浅底彩字按钮」的样子。
 */
fun virgoColorScheme(hue: Float, dark: Boolean): ColorScheme =
    if (dark) darkScheme(hue) else lightScheme(hue)

private fun lightScheme(hue: Float): ColorScheme = lightColorScheme(
    primary = oklch(LightPrimaryLightness, LightPrimaryChroma, hue),
    onPrimary = oklch(0.25f, 0.02f, hue),
    primaryContainer = oklch(0.95f, 0.025f, hue),
    onPrimaryContainer = oklch(0.55f, 0.12f, hue),
    inversePrimary = oklch(DarkPrimaryLightness, DarkPrimaryChroma, hue),
    secondary = oklch(0.55f, 0.02f, hue),
    onSecondary = oklch(1f, 0f, hue),
    secondaryContainer = oklch(0.93f, 0.01f, hue),
    onSecondaryContainer = oklch(0.32f, 0.02f, hue),
    tertiary = oklch(0.60f, 0.10f, hue),
    onTertiary = oklch(1f, 0f, hue),
    tertiaryContainer = oklch(0.93f, 0.03f, hue),
    onTertiaryContainer = oklch(0.30f, 0.08f, hue),
    error = Fixed.ErrorRed,
    onError = Fixed.White,
    errorContainer = Fixed.ErrorRedContainer,
    onErrorContainer = Fixed.OnErrorRedContainer,
    background = Neutral(0.95f),
    onBackground = Neutral(0.25f),
    surface = Neutral(0.95f),
    onSurface = Neutral(0.25f),
    surfaceVariant = Neutral(0.90f),
    onSurfaceVariant = Neutral(0.48f),
    surfaceContainerLowest = Neutral(1f),
    surfaceContainerLow = Neutral(0.98f),
    surfaceContainer = Neutral(0.925f),
    surfaceContainerHigh = Neutral(0.90f),
    surfaceContainerHighest = Neutral(0.87f),
    outline = Neutral(0.70f),
    outlineVariant = Neutral(0.85f),
    inverseSurface = Neutral(0.22f),
    inverseOnSurface = Neutral(0.96f),
    scrim = Fixed.Black,
)

private fun darkScheme(hue: Float): ColorScheme = darkColorScheme(
    primary = oklch(DarkPrimaryLightness, DarkPrimaryChroma, hue),
    onPrimary = oklch(0.22f, 0.03f, hue),
    primaryContainer = oklch(0.33f, 0.035f, hue),
    onPrimaryContainer = oklch(0.75f, 0.10f, hue),
    inversePrimary = oklch(LightPrimaryLightness, LightPrimaryChroma, hue),
    secondary = oklch(0.80f, 0.02f, hue),
    onSecondary = oklch(0.24f, 0.02f, hue),
    secondaryContainer = oklch(0.30f, 0.01f, hue),
    onSecondaryContainer = oklch(0.90f, 0.01f, hue),
    tertiary = oklch(0.78f, 0.08f, hue),
    onTertiary = oklch(0.22f, 0.03f, hue),
    tertiaryContainer = oklch(0.33f, 0.03f, hue),
    onTertiaryContainer = oklch(0.90f, 0.03f, hue),
    error = Fixed.ErrorRedDark,
    onError = Fixed.OnErrorRedDark,
    errorContainer = Fixed.ErrorRedContainerDark,
    onErrorContainer = Fixed.OnErrorRedContainerDark,
    background = Neutral(0.16f),
    onBackground = Neutral(0.93f),
    surface = Neutral(0.16f),
    onSurface = Neutral(0.93f),
    surfaceVariant = Neutral(0.34f),
    onSurfaceVariant = Neutral(0.74f),
    surfaceContainerLowest = Neutral(0.12f),
    surfaceContainerLow = Neutral(0.20f),
    surfaceContainer = Neutral(0.22f),
    // 卡片那一档：那个项目的深色卡底是 0.23，比页面亮一档 —— 夜间「卡片浮起」才成立。
    surfaceContainerHigh = Neutral(0.24f),
    surfaceContainerHighest = Neutral(0.28f),
    outline = Neutral(0.58f),
    outlineVariant = Neutral(0.36f),
    inverseSurface = Neutral(0.93f),
    inverseOnSurface = Neutral(0.20f),
    scrim = Fixed.Black,
)

/** 中性梯：只有亮度，没有色相 —— 大面积底色不跟着主题色漂。 */
private fun Neutral(lightness: Float): Color = oklch(lightness = lightness, chroma = 0f, hue = 0f)

/**
 * 把 oklch 换算成 sRGB。
 *
 * 为什么不用 `Color.hsl()`：HSL 的 L 不是感知亮度 —— 同样 L=50% 的黄比蓝亮一大截，
 * 套进同一张表，换色相就成了「有的主题亮、有的主题闷」。oklch 的 L 是感知均匀的，
 * 这正是那套配色能用「一个色相」撑住整套界面的原因。
 *
 * 色域按「收浓度」处理而不是直接钳分量：琥珀(60°)、青碧(190°) 在低亮度时撑不住高浓度，
 * 硬钳会把色相掰向红或黑（琥珀钳成砖红）。减饱和只掉浓度，色相仍然是对的 ——
 * 这也是 CSS 在 oklch 上自动做的色域映射。
 */
internal fun oklch(lightness: Float, chroma: Float, hue: Float): Color {
    val straight = lab(lightness, chroma, hue)
    if (straight.inSrgb()) return straight.toColor()

    // 二分收 chroma，直到刚好落回 sRGB。12 次收敛到 0.19/4096，肉眼无从分辨。
    var low = 0f
    var high = chroma
    repeat(12) {
        val mid = (low + high) / 2f
        if (lab(lightness, mid, hue).inSrgb()) low = mid else high = mid
    }
    return lab(lightness, low, hue).toColor()
}

/** 线性 sRGB 下的一个颜色；色域判断必须在线性空间里做，否则边界不对。 */
private class LinearRgb(val r: Double, val g: Double, val b: Double) {
    fun inSrgb(): Boolean =
        r >= -GamutEpsilon && r <= 1 + GamutEpsilon &&
            g >= -GamutEpsilon && g <= 1 + GamutEpsilon &&
            b >= -GamutEpsilon && b <= 1 + GamutEpsilon

    fun toColor(): Color = Color(r.toSrgb(), g.toSrgb(), b.toSrgb())
}

/** oklab → 三次方 → 线性 sRGB。 */
private fun lab(lightness: Float, chroma: Float, hue: Float): LinearRgb {
    val h = Math.toRadians(hue.toDouble())
    val a = chroma * cos(h)
    val b = chroma * sin(h)

    val l = (lightness + 0.3963377774 * a + 0.2158037573 * b).toDouble().pow(3)
    val m = (lightness - 0.1055613458 * a - 0.0638541728 * b).toDouble().pow(3)
    val s = (lightness - 0.0894841775 * a - 1.2914855480 * b).toDouble().pow(3)

    return LinearRgb(
        r = 4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
        g = -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
        b = -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s,
    )
}

/** 线性分量 → sRGB 传递函数（伽马编码）。 */
private fun Double.toSrgb(): Float {
    val encoded = if (this <= 0.0031308) 12.92 * this else 1.055 * this.pow(1 / 2.4) - 0.055
    return encoded.coerceIn(0.0, 1.0).toFloat()
}

/** 色域判定的容差：刚好压在边界上的分量不该被判成域外。 */
private const val GamutEpsilon = 1e-4

/** 与主题无关的固定色：纯黑纯白与错误色。 */
private object Fixed {
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF000000)

    val ErrorRed = Color(0xFFBA1A1A)
    val ErrorRedContainer = Color(0xFFFFDAD6)
    val OnErrorRedContainer = Color(0xFF410002)
    val ErrorRedDark = Color(0xFFFFB4AB)
    val OnErrorRedDark = Color(0xFF690005)
    val ErrorRedContainerDark = Color(0xFF93000A)
    val OnErrorRedContainerDark = Color(0xFFFFDAD6)
}

/**
 * Material 语义色之外的业务语义色：运行态、流量方向、警示。
 * 页面通过 `VirgoTheme.colors` 读取，避免各处硬编码颜色。
 *
 * 同样不跟主题走：绿色永远是「在跑」，不因为用户把色相拖到玫红就变成粉色。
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
    running = Color(0xFF1B873F),
    runningSoft = Color(0xFFD8F5E3),
    stopped = Color(0xFF45464F),
    stoppedSoft = Color(0xFFE7E5EE),
    warning = Color(0xFFB26A00),
    warningSoft = Color(0xFFFFEBC7),
    download = Color(0xFF2563EB),
    upload = Color(0xFF7C3AED),
)

internal val DarkSemanticColors = VirgoSemanticColors(
    running = Color(0xFF4ADE80),
    runningSoft = Color(0xFF12351F),
    stopped = Color(0xFFC6C5D0),
    stoppedSoft = Color(0xFF2C2D35),
    warning = Color(0xFFFFB95C),
    warningSoft = Color(0xFF3A2A0C),
    download = Color(0xFF8AB4FF),
    upload = Color(0xFFC4A7FF),
)
