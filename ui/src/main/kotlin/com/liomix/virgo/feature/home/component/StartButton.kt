package com.liomix.virgo.feature.home.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.common.rememberShaker
import com.liomix.virgo.component.AccentBadge
import com.liomix.virgo.component.AccentBadgeDefaults
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.designsystem.Haptic
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.ui.R
import kotlinx.coroutines.isActive

/**
 * 首页的主按钮：与底栏首页同一枚玻璃宝石（见 [AccentBadge]），只是大一圈、会呼吸。
 *
 * ## 为什么和底栏共用那枚
 *
 * 它们是同一件事的两个入口：底栏那枚是"我在首页"，这枚是"把隧道打开"。共用一套画法，
 * 换主题色时两处一起变色；分开画的话，迟早一枚是薄荷、一枚是旧绿。
 *
 * ## 状态靠"亮与暗"，不靠换颜色
 *
 * 未启动：光熄灭、整体压暗、飞机停在末帧；启动中：宝石亮起来、飞机开始飞；
 * 已启动：宝石再往语义绿靠一档、提亮（`live = 1`）—— "连上了"与"正在连"因此看得出先后。
 * 以前盘面在灰 `#6B7175` 与 `runningSoft` 之间换色，那是"用一个颜色说一件事"；
 * 现在这枚宝石本身就是主题色，"在不在跑"交给光来说，比换底色准。
 *
 * ## 三处反馈，各管一件事
 *
 * - **按下**：整盘缩到 0.94 再弹回；
 * - **震动**：`Haptic.Soft`，一下"接收到了"的手感（与代理页切节点同一档）；
 * - **呼吸**：跑起来之后外发光一明一暗地走；静止时连动画都不留。
 *
 * 涟漪去掉了：宝石的底色是渐变，一圈方形涟漪落在上面只会像脏了一块；按下的反馈交给缩放。
 *
 * ## 动画为什么自己算进度
 *
 * `home_start.json` 只有 900ms（53 帧 @60fps）。靠播放器"播一遍"的话，一次启动那么长的
 * 过程里它早就播完了 —— 看着就像没播。所以进度由这里自己驱动：启动中与运行中一遍遍
 * 往前播（0→1 再来一遍），停下固定回末帧。
 *
 * 素材本来就是一条闭合循环（第 20 帧与第 73 帧的飞机逐位相同），所以"从头再来"没有跳变。
 *
 * @param running 代理是否在运行。由数据层给，按钮不自己记账
 * @param onToggle 点击回调：运行中就停止，否则启动
 * @param busy 正在启动：宝石亮着、动画在飞，但不可再点（免得连点触发两次启动）
 */
@Composable
fun StartButton(
    running: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false,
) {
    val shaker = rememberShaker()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) StartButtonDefaults.PressedScale else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "startScale",
    )

    // 什么时候飞：启动中要飞（它在"做事"），跑起来之后也要飞（它在"活着"）。
    val flying = busy || running

    // 「有多活」：真正连上之后宝石往语义绿靠、提亮一档（见 AccentBadge 的 `live`）。
    // 启动中还不算 —— 那时候是"在连"，不是"连上了"，宝石仍是主题色，只是亮了。
    val live by animateFloatAsState(
        targetValue = if (running) 1f else 0f,
        animationSpec = tween(Motion.Slow),
        label = "startLive",
    )

    // 自己驱动的进度：**只向前**，一圈接一圈，直到停下。
    val progress = remember { Animatable(1f) }
    LaunchedEffect(flying) {
        if (!flying) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        while (isActive) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(StartButtonDefaults.CycleMs, easing = LinearEasing),
            )
        }
    }

    AccentBadge(
        size = StartButtonDefaults.Size,
        hue = LocalAppearance.current.appearance.hue,
        // 启动中也算"亮着"：这段时间正是它在做事。
        active = flying,
        pulse = true,
        live = live,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            // 涟漪不要（见类注释）；可点性交给 clickable，缩放是按下唯一的视觉反馈。
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !busy,
                role = Role.Button,
                onClickLabel = if (running) "停止代理" else "启动代理",
                onClick = {
                    shaker.shake(Haptic.Soft)
                    onToggle()
                },
            ),
    ) {
        LottieIcon(
            rawRes = R.raw.home_start,
            size = StartButtonDefaults.ArtSize,
            zoom = StartButtonDefaults.ArtZoom,
            tint = AccentBadgeDefaults.IconTint,
            // 进度由上面那个循环驱动，播放器本身不计时。
            progress = { progress.value },
            contentDescription = if (running) "停止代理" else "启动代理",
        )
    }
}

/** [StartButton] 的默认规格。 */
object StartButtonDefaults {
    /** 盘子直径。144dp 远大于最小可点尺寸，也还压得住整页。 */
    val Size: Dp = 144.dp

    /**
     * 素材边长。
     *
     * `home_start.json` 的图形占画布约 88%（末帧 449×413 / 512），按画布尺寸画会缩水一圈，
     * 所以画框取 112dp、再用 [ArtZoom] 把那一圈留白放大出去。
     */
    val ArtSize: Dp = 112.dp

    /** 画布补偿：512 / 449 ≈ 1.14。 */
    const val ArtZoom = 1.14f

    /** 按下时缩到多少。再小就显得按钮被压扁了。 */
    const val PressedScale = 0.94f

    /** 素材本身的时长：53 帧 @ 60fps（`ip 20 → op 73`）。循环一圈就这么长。 */
    const val CycleMs = 883
}
