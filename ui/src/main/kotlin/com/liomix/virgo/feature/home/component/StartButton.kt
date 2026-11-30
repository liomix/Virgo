package com.liomix.virgo.feature.home.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.common.rememberShaker
import com.liomix.virgo.component.GlassStyle
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.component.glass
import com.liomix.virgo.designsystem.Haptic
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.ui.R
import kotlinx.coroutines.isActive

/**
 * 首页的主按钮：一枚毛玻璃圆盘，里面是 lottie 纸飞机。
 *
 * ## 盘子的两种颜色
 *
 * 未启动是 `#6B7175` 的中性灰 —— "还没连"不该被主题染上色。跑起来换成 `runningSoft`
 * （不是那个饱和的绿：整盘铺满高饱和色在浅色页面上太抢，压过上面两张卡）。
 * 图标随之从白换成 `running`，深盘浅字、浅盘深字，两头都清楚。
 *
 * ## 三处反馈，各管一件事
 *
 * - **按下**：整盘缩到 0.94 再弹回，加一圈涟漪；
 * - **震动**：`Haptic.Soft`，一下"接收到了"的手感（与代理页切节点同一档）；
 * - **呼吸灯**：跑起来之后盘外那圈光一明一暗地走；静止时透明度为 0，也不留一条空转的动画。
 *
 * ## 动画为什么自己算进度
 *
 * `home_start.json` 只有 900ms（54 帧 @60fps）。靠播放器"播一遍"的话，一次启动（导配置 +
 * 要授权）那么长的过程里它早就播完了 —— 看着就像没播。所以进度由这里自己驱动：
 * 启动中与运行中一遍遍来回走（0→1→0），停下固定回末帧（素材是"画入"动画，首帧还没成形）。
 *
 * 单向循环（1 之后直接回 0）会闪：末帧是完整的纸飞机，首帧什么都没有。来回走没有那一跳。
 *
 * 顺带绕开两个坑：调用方给的进度不走 Lottie 的内部计时；也不必靠 `key` 重建播放器来"从头播"
 * （重建会让长连接重新加载，反而更容易卡在第 0 帧）。
 *
 * @param running 代理是否在运行。由数据层给，按钮不自己记账
 * @param onToggle 点击回调：运行中就停止，否则启动
 * @param busy 正在启动：循环播放且不可再点（免得连点触发两次启动）
 */
@Composable
fun StartButton(
    running: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val semantic = VirgoTheme.colors
    val shaker = rememberShaker()

    val plate by animateColorAsState(
        targetValue = if (running) semantic.runningSoft else StartButtonDefaults.StoppedPlate,
        animationSpec = tween(Motion.Medium),
        label = "startPlate",
    )
    val iconTint by animateColorAsState(
        targetValue = if (running) semantic.running else Color.White,
        animationSpec = tween(Motion.Medium),
        label = "startIconTint",
    )

    // 呼吸灯：只在跑的时候起一个无限循环；停下时直接 0。
    val breath = if (running) {
        val transition = rememberInfiniteTransition(label = "startBreath")
        val value by transition.animateFloat(
            initialValue = StartButtonDefaults.BreathMin,
            targetValue = StartButtonDefaults.BreathMax,
            animationSpec = infiniteRepeatable(
                animation = tween(StartButtonDefaults.BreathMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "startBreathAlpha",
        )
        value
    } else {
        0f
    }

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) StartButtonDefaults.PressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "startScale",
    )

    // 什么时候飞：启动中要飞（它在"做事"），跑起来之后也要飞（它在"活着"）。
    val flying = busy || running

    // 自己驱动的进度。素材只有 900ms 且是"画入"动画 —— 单向从头再来会闪一下，
    // 所以来回走：展开 → 收回 → 展开，看起来才是一条连续的动效。
    val progress = remember { Animatable(1f) }
    LaunchedEffect(flying) {
        if (!flying) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        while (isActive) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(StartButtonDefaults.CycleMs, easing = LinearEasing),
            )
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(StartButtonDefaults.CycleMs, easing = LinearEasing),
            )
        }
    }

    Box(
        modifier = modifier.size(StartButtonDefaults.GlowSize),
        contentAlignment = Alignment.Center,
    ) {
        // 光晕：中心的亮度被盘子盖住，露出来的只有那条渐隐的边。
        Box(
            modifier = Modifier
                .size(StartButtonDefaults.GlowSize)
                .graphicsLayer { alpha = breath }
                .background(
                    Brush.radialGradient(
                        listOf(
                            semantic.running.copy(alpha = StartButtonDefaults.GlowAlpha),
                            Color.Transparent,
                        ),
                    ),
                    CircleShape,
                ),
        )

        CompositionLocalProvider(LocalContentColor provides iconTint) {
            Box(
                modifier = Modifier
                    .size(StartButtonDefaults.TouchSize)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .glass(
                        style = GlassStyle(
                            fill = plate.copy(alpha = StartButtonDefaults.PlateAlpha),
                            // 白边是玻璃那道反光；盘子本身够深，白边才看得出来。
                            edge = Color.White.copy(alpha = StartButtonDefaults.EdgeAlpha),
                        ),
                        shape = CircleShape,
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        enabled = !busy,
                        role = Role.Button,
                        onClickLabel = if (running) "停止代理" else "启动代理",
                        onClick = {
                            shaker.shake(Haptic.Soft)
                            onToggle()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                LottieIcon(
                    rawRes = R.raw.home_start,
                    size = StartButtonDefaults.ArtSize,
                    zoom = StartButtonDefaults.ArtZoom,
                    tint = iconTint,
                    // 进度由上面那个循环驱动，播放器本身不计时。
                    progress = { progress.value },
                    contentDescription = if (running) "停止代理" else "启动代理",
                )
            }
        }
    }
}

/** [StartButton] 的默认规格。 */
object StartButtonDefaults {
    /** 盘面：中性灰，未启动时用。 */
    val StoppedPlate = Color(0xFF6B7175)

    /** 盘子直径。144dp 远大于最小可点尺寸，也还压得住整页。 */
    val TouchSize: Dp = 144.dp

    /** 光晕画布：比盘子大一圈，渐隐的边才有地方铺。 */
    val GlowSize: Dp = 236.dp

    /**
     * 素材边长。
     *
     * `home_start.json` 的图形占画布约 88%（末帧 449×413 / 512），按画布尺寸画会缩水一圈，
     * 所以画框取 112dp、再用 [ArtZoom] 把那一圈留白放大出去。
     */
    val ArtSize: Dp = 112.dp

    /** 画布补偿：512 / 449 ≈ 1.14。 */
    const val ArtZoom = 1.14f

    /** 盘子有多实：八成。剩下两成透上来的是页面底色。 */
    const val PlateAlpha = 0.8f

    /** 发丝边的浓度。 */
    const val EdgeAlpha = 0.3f

    /** 按下时缩到多少。再小就显得按钮被压扁了。 */
    const val PressedScale = 0.94f

    /** 素材本身的时长（54 帧 @ 60fps）。循环一圈就这么长。 */
    const val CycleMs = 900

    /** 光晕中心的浓度：中心被盘子盖住，实际只看得到边上那圈。 */
    const val GlowAlpha = 0.55f

    /** 呼吸：一个来回 2.4 秒，比心跳慢一点，像"在走"而不是"在闪"。 */
    const val BreathMs = 1_200

    /** 呼吸的两端：暗到几乎看不见、亮到看得清但不刺眼。 */
    const val BreathMin = 0.25f
    const val BreathMax = 0.85f
}
