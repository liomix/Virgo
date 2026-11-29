package com.liomix.virgo.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.layout.LocalBottomBarSpace
import com.liomix.virgo.ui.R
import kotlinx.coroutines.delay

/**
 * 轻提示的状态：一条短句，自己到点消失。
 *
 * 与 [ToastHost] 分成两半，是因为「说什么」和「画在哪」是两件事：文案由页面决定，
 * 位置由外壳决定。分成两半之后，页面只需要拿到一个 [ToastState] 就能说话，
 * 不需要知道提示出现在屏幕的哪个角。
 */
@Stable
class ToastState {
    internal var message by mutableStateOf<String?>(null)
        private set

    /** 每条消息一个号：同一句连说两次也要重新计时。 */
    internal var revision by mutableIntStateOf(0)
        private set

    /** 说一句。正在显示时会被替换掉，而不是排队 —— 排队会让提示和动作对不上号。 */
    fun show(message: String) {
        this.message = message
        revision++
    }

    /** 立刻收起。 */
    fun dismiss() {
        message = null
    }
}

@Composable
fun rememberToastState(): ToastState = remember { ToastState() }

/**
 * 轻提示的宿主，由外壳下发。
 *
 * 页面只需要「说」，不需要知道提示出现在哪儿 —— 位置是外壳的事（它才知道底栏有多高）。
 * 默认 `null`：预览、测试里没人装宿主，页面照样能组合。
 */
val LocalToast = staticCompositionLocalOf<ToastState?> { null }

/** 取一个「说一句」的动作。宿主没装时什么也不做，不会崩。 */
@Composable
fun rememberToast(): (String) -> Unit {
    val state = LocalToast.current
    return remember(state) { { message -> state?.show(message) } }
}

/**
 * 轻提示的宿主：放在界面最外层，平时什么都不画。
 *
 * ## 为什么是「假」毛玻璃
 *
 * 提示的生命只有两秒多，而真毛玻璃要先把整屏内容重新录一遍再糊 —— 为一个瞬时的东西
 * 多付一次离屏渲染，不值。它底下本来也只压着一层纯色页面底，糊与不糊是同一张图。
 * 所以这里用 [GlassStyle.raised]：透一点、有一圈发丝边、加一层投影，读起来就是「浮在上面」。
 *
 * 真正的毛玻璃留给会停留的东西（弹层），见 [BasePop]。
 *
 * ## 位置
 *
 * 贴底居中，并且让开底栏 —— [LocalBottomBarSpace] 就是外壳下发的「底栏占多高」，
 * 提示据此决定自己该浮在哪，页面与外壳都不必知道对方的尺寸。
 *
 * @param state 由 [rememberToastState] 创建，页面调 `show` 说话
 */
@Composable
fun ToastHost(
    state: ToastState,
    modifier: Modifier = Modifier,
) {
    var lastMessage by remember { mutableStateOf("") }

    // 每条消息重新计时；收起之后 `message` 变 null，但退出动画期间还要显示上一句文字。
    LaunchedEffect(state.revision) {
        val current = state.message ?: return@LaunchedEffect
        lastMessage = current
        delay(ToastDefaults.DurationMs)
        state.dismiss()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = state.message != null,
            enter = fadeIn(tween(Motion.Fast)) + scaleIn(tween(Motion.Medium), initialScale = 0.92f),
            exit = fadeOut(tween(Motion.Fast)) + scaleOut(tween(Motion.Fast), targetScale = 0.96f),
        ) {
            Row(
                modifier = Modifier
                    .padding(bottom = LocalBottomBarSpace.current + Space.xxl)
                    .padding(horizontal = Space.xl)
                    .widthIn(max = ToastDefaults.MaxWidth)
                    // 投影在外、填充在内：影子表达「浮起来」，玻璃表达「透」。
                    .shadow(elevation = ToastDefaults.ShadowElevation, shape = CircleShape, clip = false)
                    .glass(GlassStyle.raised(), CircleShape)
                    .padding(horizontal = Space.lg, vertical = Space.md)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                LottieIcon(
                    rawRes = R.raw.toast,
                    size = ToastDefaults.IconSize,
                    // 素材自带配色（奶油底 + 勾），染色会糊成一团。
                    themed = false,
                    // 图形只占画布约八成（见 [ToastDefaults.IconZoom]），
                    // 不放大这一圈，28dp 的框里真正画出来的只有 22dp。
                    zoom = ToastDefaults.IconZoom,
                    iterations = 1,
                )
                Spacer(Modifier.width(ToastDefaults.IconGap))
                Text(
                    text = lastMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/** [ToastHost] 的默认规格。 */
object ToastDefaults {
    /** 停留时间：够读完一行短句，又不至于挡着用户做下一件事。 */
    const val DurationMs = 2_400L

    /** 图标边长：比正文大一圈，撑得住两行字的提示。 */
    val IconSize = 28.dp

    /**
     * 画布留白补偿：`toast.json` 的图形只占画布的约 80%（512×512，按图层变换累乘估的包围盒），
     * 不放大这一圈，28dp 的框里真正画出来的只有 22dp。
     *
     * 取 1.2 而不是精确的 1/0.785：素材里有一段下落的动画，包围盒不是居中的，
     * 放太满会把边缘顶出框外。1.2 让图形几乎填满，又留了一点余量。
     */
    const val IconZoom = 1.2f

    /** 图标与文字的间距：图标本身已经带了一圈留白，这里再留 8dp 就散了。 */
    val IconGap = Space.xs

    /** 最宽到哪儿：再长就换行，不要横成一条横幅。 */
    val MaxWidth = 320.dp

    /** 投影高度：提示是瞬时的，浮起感够用就好。 */
    val ShadowElevation = 10.dp
}
