package com.liomix.virgo.feature.home.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.VirgoIcons
import com.liomix.virgo.designsystem.VirgoTheme

/**
 * 首页的主按钮：一枚电源键，按一下启停。
 *
 * ## 为什么是圆钮而不是一整条 Button
 *
 * 这是一页里唯一的主操作，也是用户每天按得最多的一下。长条按钮的点击区是"一条"，
 * 而手指对"按中心"这件事最准；圆钮把可点区域收成一颗，位置固定、面积够大，
 * 闭着眼也能按到。它同时也是这一页的视觉重心 —— 状态文字读它、副标题解释它。
 *
 * ## 颜色说的是"现在通不通"，不是"按了会发生什么"
 *
 * 未运行：主色。那是「可以开始」的邀请。
 * 运行中：语义绿（[com.liomix.virgo.designsystem.VirgoSemanticColors.running]）。
 * 这个绿不跟主题色相走 —— 用户把主题拖成玫红，"正在运行"也不该变成玫红。
 *
 * 外圈那层淡色光晕是「它在跑」的呼吸：只有运行时才动。静止状态还在呼吸的话，
 * 这个按钮看起来像一直在催人按。
 *
 * ## 点击反馈
 *
 * 交给 [Surface] 的水波纹（已被 `CircleShape` 裁进圆内）。不自己做缩放：
 * 一个会动的圆钮，会让人以为"按下去就启动了"，而真正的状态变化要等一次真实的启停。
 *
 * @param running 代理是否在运行。由数据层给，按钮不自己记账
 * @param onToggle 点击回调：运行中就停止，否则启动
 * @param busy 正在启动：换成一枚转圈、且不可再点。启动要导配置、要授权，几秒钟里
 *   按钮如果还是那颗电源键，用户会以为没按上，接着再按第二次
 */
@Composable
fun StartButton(
    running: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val semantic = VirgoTheme.colors

    val fill by animateColorAsState(
        targetValue = if (running) semantic.running else scheme.primary,
        animationSpec = tween(Motion.Medium),
        label = "startFill",
    )
    val content by animateColorAsState(
        targetValue = if (running) Color.White else scheme.onPrimary,
        animationSpec = tween(Motion.Medium),
        label = "startContent",
    )
    // 光晕只在运行时呼吸；静止时它是一层静止的淡色，交代"这里有一颗按钮"。
    val haloAlpha = if (running) rememberBreath() else StartButtonDefaults.IdleHaloAlpha
    val shadowColor = scheme.scrim.copy(alpha = StartButtonDefaults.ShadowAlpha)

    Box(
        modifier = modifier.size(StartButtonDefaults.HaloSize),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(fill.copy(alpha = haloAlpha)),
        )

        Surface(
            onClick = onToggle,
            enabled = !busy,
            shape = CircleShape,
            // 启动中把底色调淡一档：它此刻不接受点按，颜色先说出这件事。
            color = if (busy) fill.copy(alpha = StartButtonDefaults.BusyFillAlpha) else fill,
            contentColor = content,
            modifier = Modifier
                .size(StartButtonDefaults.Size)
                // 投影在外、填充在内：它要读成"浮在页面上的一颗键"。
                .shadow(
                    elevation = StartButtonDefaults.ShadowElevation,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = shadowColor,
                    spotColor = shadowColor,
                ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(StartButtonDefaults.BusyIndicatorSize),
                        color = content,
                        strokeWidth = StartButtonDefaults.BusyStroke,
                    )
                } else {
                    Icon(
                        imageVector = VirgoIcons.Power,
                        contentDescription = if (running) "停止代理" else "启动代理",
                        modifier = Modifier.size(StartButtonDefaults.IconSize),
                    )
                }
            }
        }
    }
}

/** 运行时的呼吸：亮度在一个很窄的区间里来回，够看出"活着"，不至于闪。 */
@Composable
private fun rememberBreath(): Float {
    val transition = rememberInfiniteTransition(label = "startBreath")
    val alpha by transition.animateFloat(
        initialValue = StartButtonDefaults.RunningHaloMin,
        targetValue = StartButtonDefaults.RunningHaloMax,
        animationSpec = infiniteRepeatable(
            animation = tween(StartButtonDefaults.BreathMs, easing = Motion.Standard),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "startBreathAlpha",
    )
    return alpha
}

/** [StartButton] 的默认规格。 */
object StartButtonDefaults {
    /**
     * 按钮直径。
     *
     * 96dp 是"一眼就是主操作"的下限：再小就混进卡片里的一堆控件，再大在小屏上会把
     * 状态文字挤出首屏。
     */
    val Size: Dp = 96.dp

    /** 光晕直径：比按钮大一圈，像一圈扩散到一半的光。 */
    val HaloSize: Dp = 128.dp

    /** 电源符号边长：圆的三分之一多一点，留得住四周的空白。 */
    val IconSize: Dp = 40.dp

    /** 浮起高度：比卡片高、比弹层低 —— 它是一颗键，不是一层浮层。 */
    val ShadowElevation: Dp = 18.dp

    /** 阴影浓度。与弹层同一档：只在边缘留一圈"离开页面"的暗示，不糊黑边。 */
    const val ShadowAlpha = 0.28f

    /** 静止时的光晕：一层很淡的同色底，让按钮和页面之间有个过渡。 */
    const val IdleHaloAlpha = 0.10f

    /** 启动中的底色浓度：淡到能看出"暂不可按"，又还是同一颗键。 */
    const val BusyFillAlpha = 0.55f

    /** 启动中转圈的边长：比电源符号小一圈，圆里留得住气。 */
    val BusyIndicatorSize: Dp = 28.dp

    /** 转圈的线宽。细一点才像"正在进行"，粗了像加载失败的重试图标。 */
    val BusyStroke: Dp = 2.5.dp

    /** 呼吸的上下限：区间窄才像呼吸，宽了就是闪烁。 */
    const val RunningHaloMin = 0.12f
    const val RunningHaloMax = 0.22f

    /** 一次呼吸的半程。 */
    const val BreathMs = 1_500
}
