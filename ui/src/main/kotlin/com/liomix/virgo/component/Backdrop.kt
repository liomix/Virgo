package com.liomix.virgo.component

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 背景采样器：把一个区域的内容录进图层，供玻璃在**自己身后**取用。
 *
 * 这是 `backdrop-filter` 在 Compose 里的等价做法 —— 不是给玻璃加模糊（那只会糊自己），
 * 而是把「玻璃背后的东西」先录下来，模糊后再画进玻璃的形状里。
 *
 * ## 必须成对使用
 *
 * - 内容侧：[Modifier.captureBackdrop] 把内容录进 [source] 并正常绘制，输出与原样一致；
 * - 玻璃侧：[Modifier.backdropBlur] 在绘制时把 [source] 模糊一份、裁剪到玻璃形状。
 *
 * 顺序有要求：**采集方必须在绘制顺序上早于使用方**（同一帧内），否则拿到的是上一帧的画面。
 * 两者通常是兄弟节点，采集方在左、玻璃在右。
 */
@Stable
class BackdropState internal constructor(
    internal val source: GraphicsLayer,
    internal val blurred: GraphicsLayer,
)

val LocalBackdropState = staticCompositionLocalOf<BackdropState?> { null }

/** 创建一份背景采样器。整个界面通常只需要一个。 */
@Composable
fun rememberBackdropState(): BackdropState {
    val source = rememberGraphicsLayer()
    val blurred = rememberGraphicsLayer()
    return remember(source, blurred) { BackdropState(source, blurred) }
}

/**
 * 把本节点的内容录进 [state]，再原样画出来。
 *
 * 录与画是同一份内容，所以调用方看不到任何变化；代价是每帧多一次离屏录制。
 * 只应挂在**整屏内容**这一层，不要挂在每个卡片上。
 */
fun Modifier.captureBackdrop(state: BackdropState): Modifier = drawWithContent {
    val content = this
    state.source.record(
        density = this,
        layoutDirection = layoutDirection,
        size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
    ) {
        with(content) { drawContent() }
    }
    drawLayer(state.source)
}

/**
 * 在自身形状内画出「背后内容的模糊副本」。
 *
 * 绘制步骤：把采集到的整屏图层按自身位置反向平移 → 录进模糊图层 → 裁到 [shape]。
 * 平移的意义是从整屏图里"对齐"出自己覆盖的那一小块，而不是把整屏缩进来。
 *
 * Android 12（API 31）以下没有 `RenderEffect`，这里直接不画 —— 玻璃的填充色仍然生效，
 * 只是少了背后的模糊，退化成普通半透明，而不是画一块没糊的复制品。
 *
 * @param offset 自身在根坐标系里的位置，用于对齐整屏图层
 * @param blurRadius 模糊半径；14~18dp 与 CSS `blur(11px)` 观感接近
 */
fun Modifier.backdropBlur(
    state: BackdropState?,
    shape: Shape,
    offset: () -> Offset,
    blurRadius: Dp = 16.dp,
): Modifier {
    if (state == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return this

    return drawWithContent {
        val radiusPx = blurRadius.toPx()
        val origin = offset()

        state.blurred.renderEffect = BlurEffect(radiusPx, radiusPx, TileMode.Clamp)
        state.blurred.record(
            density = this,
            layoutDirection = layoutDirection,
            size = IntSize(size.width.roundToInt(), size.height.roundToInt()),
        ) {
            // 反向平移：让整屏图里"本控件覆盖的那一块"落在图层原点。
            translate(-origin.x, -origin.y) {
                drawLayer(state.source)
            }
        }

        clipToShape(shape) {
            drawLayer(state.blurred)
        }

        // 模糊层画完再画自己的内容（玻璃填充与发丝边由后续 Modifier 提供）。
        drawContent()
    }
}

private inline fun DrawScope.clipToShape(shape: Shape, block: DrawScope.() -> Unit) {
    val outline = shape.createOutline(size, layoutDirection, this)
    val path = Path().apply { addOutline(outline) }
    clipPath(path) { block() }
}
