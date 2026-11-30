package com.liomix.virgo.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.oklch

/**
 * 一枚「玻璃宝石」圆盘：底栏正中那个入口用的样子。
 *
 * ## 为什么是画出来的，不是一张图
 *
 * 这个圆要跟着主题色相走 —— 换到玫红就是一枚粉红宝石，换回青绿就是薄荷。一张贴图做不到
 * 这件事，除非为每个色相备一张。所以这里由六层叠出来，全部从**一个色相**推：
 *
 * 1. **光晕**：圆外一圈径向渐变，只在激活时亮起来 —— 宝石自己发光，不是描了一圈边；
 * 2. **玻璃主体**：从右上到左下的线性渐变，右上偏蓝（色相 +55°）、左下压暗，
 *    像光从右上方照进来；
 * 3. **镜面高光**：偏右下的一团散光，边缘一路淡到透明 —— 玻璃的「滑」来自这一层；
 * 4. **亮环**：一圈扫掠渐变的白边（近白、带一点主题色），亮面在左与下、
 *    背光面在右与上，厚度由此读得出来；
 * 5. **内环**：亮环里再收一道极淡的白，像玻璃边缘被光透过去；
 * 6. **内容**：图标压在最上面，白色 —— 玻璃本身够深，白图标在明暗两种主题下都立得住。
 *
 * ## 「在跑」为什么是提亮 + 往绿偏，而不是换一套配色
 *
 * 换色会让这枚宝石在玫红主题下忽然变绿，与整页断开。所以"在跑"做成一次**同族的偏移**：
 * 色相往语义绿（`VirgoSemanticColors.running` 那一族）拉 25%，浓度提两成半，明度抬 0.035。
 * 青绿主题下这是"更亮更浓的薄荷"，玫红主题下是"从粉偏向珊瑚"—— 都是同一枚宝石被点亮，
 * 而不是换了一枚。
 *
 * 单靠色相是不够的：默认 165° 离语义绿只有 15°，拉 25% 只差 3.8°，肉眼几乎看不出来；
 * 真正让人看出"亮了"的是浓度与明度那一点提升。
 *
 * ## 为什么图标固定用白
 *
 * 圆底不再取 `onSurface`/`primary` 那种与主题明暗绑定的色，而是一块饱和的彩色玻璃：
 * 无论浅色还是深色主题，它都是一块"透光的深色玻璃"。配 `onPrimary`（浅色主题下是深字）
 * 会糊成一团，所以这一枚的图标色固定为近白，跟着玻璃走，而不是跟着明暗翻面。
 *
 * @param size 直径
 * @param hue 主题色相（见 `Appearance.hue`）—— 圆盘的所有颜色都由它推出来
 * @param active 是不是当前选中项：未选中时整体压暗、光晕熄灭
 * @param pulse 亮着的时候让光呼吸（启动键用）。底栏那枚不开 —— 常驻元素一直明暗会喧宾夺主
 * @param live 「有多活」：0 = 就是主题色本身，1 = 往语义绿（`running`）靠并提亮。
 *   启动键在跑起来时给 1，底栏那枚恒为 0 —— 它只是"我在首页"，没有"在跑"这回事
 * @param content 压在玻璃上的内容（一般是 lottie 图标）
 */
@Composable
fun AccentBadge(
    size: Dp,
    hue: Float,
    active: Boolean,
    modifier: Modifier = Modifier,
    pulse: Boolean = false,
    live: Float = 0f,
    content: @Composable () -> Unit,
) {
    val colors = remember(hue, live) { BadgeColors(hue, live) }
    val lit by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(Motion.Slow),
        label = "badgeGlow",
    )

    // 呼吸：光一明一暗地走。只在"亮着且要呼吸"时起一个无限循环，停下时连动画都不留。
    // （底栏那枚不呼吸 —— 常驻元素一直明暗会有心跳感，喧宾夺主；启动键是"正在做事"，才该动。）
    val breath = if (pulse && active) {
        val transition = rememberInfiniteTransition(label = "badgePulse")
        val value by transition.animateFloat(
            initialValue = AccentBadgeDefaults.PulseMin,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(AccentBadgeDefaults.PulseMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "badgePulseValue",
        )
        value
    } else {
        1f
    }
    val glow = lit * breath
    val dim by animateFloatAsState(
        targetValue = if (active) 1f else AccentBadgeDefaults.InactiveAlpha,
        animationSpec = tween(Motion.Slow),
        label = "badgeAlpha",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = this.size.minDimension / 2f
            val ring = radius * AccentBadgeDefaults.RingRatio
            val middle = center

            // 未选中时靠"光弱下去"而不是整套换色：环、高光、外发光都按 dim 衰减。
            // 特意不用 `graphicsLayer { alpha }` 压整枚 —— 那会生成一张与节点同大的离屏图层，
            // 画到圆外的外发光正好被边界裁掉。
            fun Color.faded(base: Float = 1f) = copy(alpha = base * dim)

            // 1. 光晕：内一半被玻璃盖住，露在圆外的就是那圈"发出来的光"。
            if (glow > 0.01f) {
                val outer = radius * AccentBadgeDefaults.GlowScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            1f - AccentBadgeDefaults.GlowWidth to
                                colors.glow.copy(alpha = AccentBadgeDefaults.GlowAlpha * glow * dim),
                            1f to Color.Transparent,
                        ),
                        center = middle,
                        radius = outer,
                    ),
                    radius = outer,
                    center = middle,
                )
            }

            // 2. 玻璃主体：右上偏蓝、左下压暗。
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(colors.cool, colors.body, colors.deep),
                    start = Offset(middle.x + radius * BadgeLightDx, middle.y - radius * BadgeLightDy),
                    end = Offset(middle.x - radius * BadgeLightDx, middle.y + radius * BadgeLightDy),
                ),
                radius = radius,
                center = middle,
            )

            // 3. 镜面高光：偏右下，边缘淡成透明。画在整圆上，多出来的部分自然被圆裁掉。
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = AccentBadgeDefaults.HighlightAlpha * dim),
                        Color.White.copy(alpha = AccentBadgeDefaults.HighlightAlpha / 5f * dim),
                        Color.Transparent,
                    ),
                    center = Offset(
                        middle.x + radius * AccentBadgeDefaults.HighlightDx,
                        middle.y + radius * AccentBadgeDefaults.HighlightDy,
                    ),
                    radius = radius * AccentBadgeDefaults.HighlightRadius,
                ),
                radius = radius,
                center = middle,
            )

            // 4. 亮环：扫掠渐变（0° 在三点钟、顺时针）。下半与左侧最亮，上半稍收 ——
            //    光从右上打来，左下那一圈是掠射光，最抢眼。
            drawCircle(
                brush = Brush.sweepGradient(
                    colorStops = arrayOf(
                        0f to colors.rim.faded(0.75f),
                        0.25f to colors.rim.faded(),
                        0.5f to colors.rim.faded(),
                        0.75f to colors.rim.faded(0.6f),
                        1f to colors.rim.faded(0.75f),
                    ),
                    center = middle,
                ),
                radius = radius - ring / 2f,
                center = middle,
                style = Stroke(width = ring),
            )

            // 5. 内环：再收一道极淡的白，像光从玻璃边缘透过去。
            drawCircle(
                color = colors.rim.faded(AccentBadgeDefaults.InnerRingAlpha),
                radius = radius - ring * AccentBadgeDefaults.InnerRingOffset,
                center = middle,
                style = Stroke(width = ring * AccentBadgeDefaults.InnerRingWidth),
            )
        }

        Box(modifier = Modifier.graphicsLayer { alpha = dim }) { content() }
    }
}

/**
 * 从色相推出来的五个色。同一个色相，四个明度 + 一个偏移色相 —— 宝石的"多色"其实是同一色相的光。
 *
 * [live] 只动三个东西：色相往绿的偏移量、浓度、明度。层与层的相对关系（谁冷谁暗）不变，
 * 所以亮起来之后仍然是同一枚宝石，不是另一张图。
 */
private class BadgeColors(hue: Float, live: Float) {
    private val h = blendHue(hue, RunningHue, AccentBadgeDefaults.RunningBlend * live)
    private val chroma = 1f + AccentBadgeDefaults.RunningChroma * live
    private val lift = AccentBadgeDefaults.RunningLightness * live

    /** 右上：色相往蓝偏，玻璃的冷面。 */
    val cool = oklch(0.62f + lift, 0.15f * chroma, h + 55f)

    /** 中间：主题色当前那一档。 */
    val body = oklch(0.74f + lift, 0.13f * chroma, h + 5f)

    /** 左下：压暗，玻璃的厚处。 */
    val deep = oklch(0.40f + lift / 2f, 0.10f * chroma, h - 10f)

    /** 亮环：近白，只留一点色，才像"光"而不是"描边"。 */
    val rim = oklch(0.96f, 0.05f * chroma, h + 15f)

    /** 外发光：比环再饱和一点，散开之后才有颜色。 */
    val glow = oklch(0.85f + lift, 0.13f * chroma, h + 10f)
}

/**
 * 两个色相之间按**最短的一边**插值。
 *
 * 直接线性插值的话，350° → 150° 会绕经 0° 与 90°，扫过一大片与两端都无关的颜色。
 */
private fun blendHue(from: Float, to: Float, amount: Float): Float {
    var delta = (to - from).mod(360f)
    if (delta > 180f) delta -= 360f
    return from + delta * amount
}

/** [AccentBadge] 的默认规格。 */
object AccentBadgeDefaults {
    /**
     * 亮环宽度（占半径的比例），不是绝对 dp。
     *
     * 同一枚盘子要能长成 46dp 的底栏宝石，也要能长成 144dp 的启动键：写死 1.6dp 的话，
     * 放到启动键上就成了根头发丝。按比例给，两边都是"粗到看得出是边、细到不像描框"。
     */
    const val RingRatio = 0.07f

    /** 未选中时整枚的浓度：退到背景里，但仍看得出是同一枚宝石。 */
    const val InactiveAlpha = 0.72f

    /**
     * 外发光的半径倍数。
     *
     * 1.18 而不是更大：底栏 56dp、圆盘 46dp，上下各只剩 5dp —— 光散得再远就被栏裁成一条硬边了。
     */
    const val GlowScale = 1.18f

    /** 发光带的宽度（占外半径的比例）。 */
    const val GlowWidth = 0.34f

    /** 发光的浓度。 */
    const val GlowAlpha = 0.55f

    /**
     * 「在跑」时色相往语义绿拉多少。
     *
     * 只有四分之一：足够让青绿更绿、暖色更亮，又不至于把宝石整个换成另一种颜色。
     */
    const val RunningBlend = 0.25f

    /** 「在跑」时浓度提多少（比例）与明度抬多少。 */
    const val RunningChroma = 0.25f
    const val RunningLightness = 0.035f

    /** 呼吸的两端：一明一暗，慢到像"在走"而不是"在闪"。 */
    const val PulseMin = 0.35f
    const val PulseMs = 1_200

    /** 镜面高光的浓度与位置（相对半径）。 */
    const val HighlightAlpha = 0.5f
    const val HighlightDx = 0.18f
    const val HighlightDy = 0.34f
    const val HighlightRadius = 0.95f

    /** 内环的位置与浓度：紧贴亮环内侧，比它淡得多。 */
    const val InnerRingOffset = 2.4f
    const val InnerRingWidth = 0.5f
    const val InnerRingAlpha = 0.3f

    /**
     * 压在玻璃上的图标色。
     *
     * 写死近白而不跟明暗翻面：圆底在两种主题下都是"透光的深色玻璃"，
     * 跟着翻面（浅色主题取深字）反而会糊掉。
     */
    val IconTint = Color(0xF2FFFFFF)
}

/**
 * 语义绿那一族的色相。
 *
 * 与 `VirgoSemanticColors.running`（日间 `#1B873F`、夜间 `#4ADE80`）同族：两者的 oklch 色相
 * 分别是 149.2° 与 151.7°，取中间。这里只借它的色相，明度与浓度仍由宝石自己的分层决定。
 */
private const val RunningHue = 150f

/** 光源方向：右下为正斜率的偏移，右上偏冷。 */
private const val BadgeLightDx = 0.6f
private const val BadgeLightDy = 0.9f
