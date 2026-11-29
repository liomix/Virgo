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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space

/**
 * 弹层底座：遮罩 + 一块玻璃面板，内容由调用方填。
 *
 * ## 为什么是「假」毛玻璃
 *
 * 真毛玻璃要把背后的画面录下来再糊进面板形状里（`backdrop-filter`），代价是每帧一次离屏，
 * 而且要求宿主已经把背景录进 [BackdropState] —— 换个页面、换个层级就取不到，退化成半透明。
 *
 * 弹层前面还压着一层遮罩：背后的画面已经被压暗过一次，再糊一遍几乎看不出来。
 * 与其为一个看不到的差别付出这份代价与依赖，不如就用「半透明填充 + 发丝边 + 投影」——
 * 与 [ToastHost] 同一套，也和卡片、底栏读起来是同一种材料。
 *
 * 于是它到哪里都能用：顶级页面、二级页、甚至别的窗口式容器里，不依赖任何宿主。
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
    val shape = MaterialTheme.shapes.extraLarge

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
                    // 投影在外、填充在内：影子表达「浮起来」，玻璃表达「透」。
                    .shadow(elevation = PopDefaults.ShadowElevation, shape = shape, clip = false)
                    .glass(GlassStyle.raised(), shape)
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
    /** 遮罩浓度：够把后面压下去，又不至于把页面变成一块黑。 */
    const val ScrimAlpha = 0.32f

    /** 面板最大宽度：手机上撑满（左右各留 [Space.xl]），平板上不至于拉成一条横幅。 */
    val MaxWidth = 420.dp

    /** 浮起高度：弹层要比底栏更「高」，才读成压在最上面的一层。 */
    val ShadowElevation = 24.dp
}
