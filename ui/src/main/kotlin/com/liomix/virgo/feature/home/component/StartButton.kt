package com.liomix.virgo.feature.home.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.ui.R

/**
 * 首页的主按钮：一架 lottie 纸飞机，按一下启停。
 *
 * ## 为什么用动画本体当按钮，而不是"圆形底 + 图标"
 *
 * 这一页只有一个动作，整块屏幕都是它的。素材本身就是一枚完整的图形（纯白单色，可以直接
 * 染色），再套一层圆底等于给一幅画配一个相框 —— 页面上会多出一个与内容无关的形状。
 * 所以点击区是一颗透明的 200dp 圆（保证点得到、涟漪收在圆内），画的是素材本身。
 *
 * ## 颜色说的是"现在通不通"
 *
 * 未运行：主色。运行中：语义绿 —— 不跟主题色相走，主题拖成玫红，"正在运行"也不该变玫红。
 * 素材是全白的，所以必须染色：白底白图等于什么都没有。
 *
 * ## 动画什么时候播
 *
 * 只在**启动过程中**播（循环）：导配置、要授权、等服务起来，这几秒里它是"正在做事"的
 * 唯一凭据。静止时停在末帧 —— 素材是"画入"动画，首帧还没成形，停在那儿看起来就像图标没了。
 *
 * @param running 代理是否在运行。由数据层给，按钮不自己记账
 * @param onToggle 点击回调：运行中就停止，否则启动
 * @param busy 正在启动：动画循环播放，且不可再点（免得连点触发两次启动）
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

    val tint by animateColorAsState(
        targetValue = if (running && !busy) semantic.running else scheme.primary,
        animationSpec = tween(Motion.Medium),
        label = "startTint",
    )
    // 运行时给它一圈很淡的同色光晕：静止不动的一张图读成"插画"，垫一层光才读成"开关"。
    val halo by animateFloatAsState(
        targetValue = if (running) StartButtonDefaults.RunningHaloAlpha else 0f,
        animationSpec = tween(Motion.Medium),
        label = "startHalo",
    )

    Box(
        modifier = modifier
            .size(StartButtonDefaults.TouchSize)
            .clip(CircleShape)
            .clickable(
                enabled = !busy,
                role = Role.Button,
                onClickLabel = if (running) "停止代理" else "启动代理",
                onClick = onToggle,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (halo > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(tint.copy(alpha = halo), CircleShape),
            )
        }

        LottieIcon(
            rawRes = R.raw.home_start,
            size = StartButtonDefaults.ArtSize,
            zoom = StartButtonDefaults.ArtZoom,
            tint = tint,
            // 启动中一直飞：动画的长度就是这次启动的长度。停下时回到末帧那张完整的图。
            playing = busy,
            iterations = if (busy) LottieConstants.IterateForever else 1,
            idleProgress = 1f,
            contentDescription = if (running) "停止代理" else "启动代理",
        )
    }
}

/** [StartButton] 的默认规格。 */
object StartButtonDefaults {
    /** 点击区直径。素材是"横向铺开"的，圆给大一点，手指落在边缘也算按中。 */
    val TouchSize: Dp = 200.dp

    /**
     * 素材边长。
     *
     * `home_start.json` 的图形占画布约 88%（末帧 449×413 / 512），按画布尺寸画会缩水一圈，
     * 所以画框取 168dp、再用 [ArtZoom] 把那一圈留白放大出去。
     */
    val ArtSize: Dp = 168.dp

    /** 画布补偿：512 / 449 ≈ 1.14。 */
    const val ArtZoom = 1.14f

    /** 运行中的光晕浓度：一层很淡的同色底，够看出"它是活的"，不至于压过图形。 */
    const val RunningHaloAlpha = 0.12f
}
