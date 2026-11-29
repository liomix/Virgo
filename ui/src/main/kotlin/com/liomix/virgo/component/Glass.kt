package com.liomix.virgo.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 玻璃：一层半透明的底面，外加一条可选的发丝边。
 *
 * ## 它不是模糊
 *
 * 「玻璃」在这里只有两件事：**透**（底下的色块隐约透出来）与**边**（一条比填充更亮或更暗
 * 的细线交代边界）。**没有模糊** —— 真正的背景模糊要先把底下的内容录进一个
 * `graphicsLayer` 再糊出来，代价是那块内容必须由组件自己拥有。做成一枚 `Modifier`
 * 就注定拿不到「我背后是什么」，所以这里不假装有。
 *
 * 也正因为不模糊，它便宜：一次半透明填充加一次描边，没有离屏、没有 `RenderEffect`。
 * 绝大多数「浮在页面上」的场合要的就是这个 —— 糊一块纯色和原样画它是同一张图。
 *
 * 真模糊只有一处：[GlassStyle.frosted] 配 `Modifier.backdropBlur`（悬浮底栏）。
 *
 * ## 三种厚度
 *
 * - [GlassStyle.raised]：浮在页面上的控件（浮起的小卡）。最实的一层。
 * - [GlassStyle.inset]：压在另一层玻璃上的小件。比它下面那层更透，才读成「凹槽」。
 * - [GlassStyle.panel]：大面积容器（底部弹窗、抽屉）。只有底色、**没有边** ——
 *   它的边界由位置、圆角和遮罩交代，再描一圈会变成一张卡片。
 *
 * 三者的差别只是浓度，取的都是 `surfaceContainer*` 同一族槽位：日间容器色比页面底色深、
 * 夜间比它浅，所以「谁在上一层」这件事在两种模式下自动翻面，不需要写死两个灰。
 */
@Immutable
data class GlassStyle(
    /** 填充色，通常带 alpha。也用来喂 `ModalBottomSheet(containerColor = ...)` 这类只收颜色的槽位。 */
    val fill: Color,
    /** 发丝边；`null` 表示不描边（面板层用它）。 */
    val edge: Color?,
) {
    companion object {
        /** 控件层：浮在页面上的小卡。 */
        @Composable
        fun raised(): GlassStyle = GlassStyle(
            fill = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = RaisedAlpha),
            edge = MaterialTheme.colorScheme.outlineVariant.copy(alpha = EdgeAlpha),
        )

        /** 凹槽层：压在另一层玻璃上的小件。 */
        @Composable
        fun inset(): GlassStyle = GlassStyle(
            fill = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = InsetAlpha),
            edge = MaterialTheme.colorScheme.outlineVariant.copy(alpha = EdgeAlpha),
        )

        /** 面板层：底部弹窗、抽屉这类大面积容器。 */
        @Composable
        fun panel(): GlassStyle = GlassStyle(
            fill = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = PanelAlpha),
            edge = null,
        )

        /**
         * 真模糊玻璃的填充：比页面底色深一档的板 + 白边。
         *
         * **只在底层真的做了模糊时用它**：没有模糊还这么透，背后就是一团没处理的色块，
         * 看起来像蒙了层雾而不是玻璃。
         *
         * 填充取 `surfaceContainerHighest` 而不是 `surface`：`surface` 就是页面底色，
         * 半透明的页面底色盖在页面上还是页面底色 —— 这条胶囊自己一点颜色都没有，
         * 看上去只剩「背后那层模糊」。于是拖动别处的滑块（比如卡片浓度）改变了背后的内容，
         * 用户会以为底栏的透明度也跟着变了。给它自己的一档色，两个滑块才互不干扰。
         *
         * @param fillAlpha 这一层有多实：用户可调（设置 → 主题 → 透明度），越低透出的
         *   模糊画面越多。默认值就是原来写死的 50%。
         */
        @Composable
        fun frosted(fillAlpha: Float = FrostedFillAlpha): GlassStyle = GlassStyle(
            fill = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = fillAlpha),
            edge = Color.White.copy(alpha = FrostedEdgeAlpha),
        )
    }
}

/**
 * 把一块玻璃铺到 [shape] 上：裁剪 → 填充 → 描边。
 *
 * 顺序是固定的，也是它存在的理由之一：**裁剪必须在填充之前**，否则圆角外的方形区域也会
 * 被涂上颜色；而调用方接在后面的点按自然就落在裁剪之内 —— 四个角点不到。
 * 把这三步拆给每个调用方手写，迟早会有人把 `clip` 写在 `clickable` 后面。
 *
 * 会裁剪子内容（图片、列表都会被收进圆角）。玻璃是一整块，溢出圆角的一角属于 bug，
 * 不是特性。
 */
fun Modifier.glass(
    style: GlassStyle,
    shape: Shape,
): Modifier = this
    .clip(shape)
    .background(color = style.fill, shape = shape)
    .then(
        if (style.edge != null) {
            Modifier.border(width = GlassStrokeWidth, color = style.edge, shape = shape)
        } else {
            Modifier
        },
    )

// 浓度与描边宽度：改这几个数等于改整套玻璃的「厚度」。
// 需要按主题分档时再提到 designsystem 的 token 里。
private const val RaisedAlpha = 0.85f
private const val InsetAlpha = 0.55f
private const val PanelAlpha = 0.94f
private const val EdgeAlpha = 0.12f
private const val FrostedFillAlpha = 0.5f
private const val FrostedEdgeAlpha = 0.3f
private val GlassStrokeWidth = 1.dp
