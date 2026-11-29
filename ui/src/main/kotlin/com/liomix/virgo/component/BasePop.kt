package com.liomix.virgo.component

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space

/**
 * 弹层底座：遮罩 + 一块真毛玻璃面板，内容由调用方填。
 *
 * ## 「真」毛玻璃
 *
 * 与 [ToastHost] 的假毛玻璃不同，这里做的是真的：面板自己不糊，而是把**背后的画面**
 * 取来模糊后画进面板形状里（[backdropBlur]，即 CSS 的 `backdrop-filter`）。
 * 弹层会停留，用户会透过它看见背后的页面 —— 那一层朦胧是它存在的理由，值得多付一次离屏。
 *
 * 代价是它必须知道自己在屏幕上的位置：[BackdropState] 里录的是整屏画面，
 * 要靠 `positionInRoot` 才能对齐出「我背后那一块」。所以面板挂了一次全局定位。
 *
 * ## 宿主需要做什么
 *
 * 模糊的素材由外壳录好（`Modifier.captureBackdrop`），并通过 [LocalBackdropState] 下发。
 * 顶级页面已经录了；如果弹层要开在二级页之上，那个二级页得自己再录一份，
 * 否则背后取到的是顶级页的画面。取不到时不会画错东西 —— `backdropBlur` 会整体跳过，
 * 退化成普通半透明。
 *
 * ## 用法
 *
 * ```kotlin
 * BasePop(visible = asking, onDismiss = { asking = false }) {
 *     Text("确定退出？")
 *     Row { Button("取消", …); Button("退出", …) }
 * }
 * ```
 *
 * 点遮罩、按返回键都会 [onDismiss]；点面板本身不会（面板把点击吃掉了）。
 *
 * @param visible 是否显示；进出都有动画，内容在关闭动画期间仍然会被绘制
 * @param onDismiss 关闭请求（遮罩、返回键）
 * @param content 面板内容。自带内边距，内容里不用再补
 */
@Composable
fun BasePop(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val backdrop = LocalBackdropState.current
    val shape = MaterialTheme.shapes.extraLarge
    // 自己在根坐标系里的位置：整屏画面录在 BackdropState 里，要靠它对齐出背后那一块。
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(Motion.Medium)),
            exit = fadeOut(tween(Motion.Fast)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 遮罩压在页面上，让「这一层之外」退到后面去；点击即关闭。
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = PopDefaults.ScrimAlpha))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } },
            )
        }

        AnimatedVisibility(
            visible = visible,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = Space.xl),
            enter = fadeIn(tween(Motion.Medium)) +
                scaleIn(tween(Motion.Slow, easing = Motion.Emphasized), initialScale = 0.94f),
            exit = fadeOut(tween(Motion.Fast)) +
                scaleOut(tween(Motion.Fast), targetScale = 0.97f),
        ) {
            Column(
                modifier = Modifier
                    .onGloballyPositioned { positionInRoot = it.positionInRoot() }
                    // 投影在外、模糊居中、填充在内：影子是「浮起来」，模糊是「透过去」。
                    .shadow(elevation = PopDefaults.ShadowElevation, shape = shape, clip = false)
                    .backdropBlur(
                        state = backdrop,
                        shape = shape,
                        offset = { positionInRoot },
                        blurRadius = PopDefaults.BlurRadius,
                    )
                    .glass(GlassStyle.frosted(fillAlpha = PopDefaults.FillAlpha), shape)
                    .widthIn(max = PopDefaults.MaxWidth)
                    // 吃掉落在面板上的点击，否则它会穿透到下面的遮罩，点哪里都关掉了。
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = Space.xl, vertical = Space.lg),
                content = content,
            )
        }
    }

    // 返回键先关弹层；`enabled` 保证不在时不去抢返回。
    BackHandler(enabled = visible) { onDismiss() }
}

/** [BasePop] 的默认规格。 */
object PopDefaults {
    /** 模糊半径：与底栏同一个量级，两者看起来才像同一种玻璃。 */
    val BlurRadius = 16.dp

    /**
     * 面板填充的浓度。比底栏实一些：弹层里有文字，背后的画面要能透过但读不清，
     * 否则一整页的字会从面板底下穿上来，抢掉面板里的内容。
     */
    const val FillAlpha = 0.78f

    /** 遮罩浓度：够把后面压下去，又不至于把页面变成一块黑。 */
    const val ScrimAlpha = 0.32f

    /** 面板最大宽度：手机上撑满（左右各留 [Space.xl]），平板上不至于拉成一条横幅。 */
    val MaxWidth = 420.dp

    /** 浮起高度：弹层要比底栏更「高」，才读成压在最上面的一层。 */
    val ShadowElevation = 24.dp
}
