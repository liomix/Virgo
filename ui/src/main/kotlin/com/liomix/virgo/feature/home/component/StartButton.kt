package com.liomix.virgo.feature.home.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.component.GlassStyle
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.component.glass
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.ui.R

/**
 * 首页的主按钮：一枚毛玻璃圆盘，里面是 lottie 纸飞机。
 *
 * ## 盘子的颜色是"页面的对比色"
 *
 * 停止时取 `inverseSurface` —— 它就是"与页面底色相反的那一层"：浅色主题下是一枚深盘，
 * 深色主题下是一枚浅盘。所以这颗按钮在两种主题里都立得住，不需要为明暗各写一套。
 * 跑起来换成语义绿（不跟主题色相走：主题拖成玫红，"正在运行"也不该变玫红）。
 *
 * 盘上的图标固定用 `inverseOnSurface`：它与盘子永不同色，两种状态下都是最清楚的那一档。
 *
 * ## 为什么是毛玻璃
 *
 * 一层九成实的填充 + 一条发丝边，剩下那一成让页面底色透上来 —— 这正是本项目里"玻璃"的
 * 定义（见 `GlassStyle`），卡片、底栏都是这套。按钮单独刷成实色的话，它会是这一页上
 * 唯一一块不透明的色块。真正的背景模糊在这里也做不了：按钮背后就是纯色页面，糊它等于没糊。
 *
 * ## 尺寸
 *
 * 144dp 的盘子 + 112dp 的图形：整页只有这一个动作，再大就喧宾夺主、也把上面的两张卡
 * 挤成配角；再小则不像"这一页的主角"。
 *
 * ## 动画什么时候播
 *
 * 只在**启动过程中**循环播放（导配置、要授权、等服务起来，这几秒里它是"正在做事"的唯一
 * 凭据）；静止时停在末帧 —— 素材是"画入"动画，首帧还没成形，停在那儿看起来就像图标没了。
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
    val scheme = MaterialTheme.colorScheme
    val semantic = VirgoTheme.colors

    val plate by animateColorAsState(
        targetValue = if (running) semantic.running else scheme.inverseSurface,
        animationSpec = tween(Motion.Medium),
        label = "startPlate",
    )

    val glassStyle = GlassStyle(
        fill = plate.copy(alpha = StartButtonDefaults.PlateAlpha),
        // 发丝边取图标色：它与盘子永不同色，明暗两种主题下都描得出来。
        edge = scheme.inverseOnSurface.copy(alpha = StartButtonDefaults.EdgeAlpha),
    )

    // 涟漪读的是 LocalContentColor：盘子是深色时默认那层深色涟漪根本看不见，
    // 所以把内容色换成盘子上那档（与图标同色）。
    CompositionLocalProvider(LocalContentColor provides scheme.inverseOnSurface) {
        Box(
            modifier = modifier
                .size(StartButtonDefaults.TouchSize)
                // glass 会先裁到圆里，点按就落在这颗圆盘之内。
                .glass(style = glassStyle, shape = CircleShape)
                .clickable(
                    enabled = !busy,
                    role = Role.Button,
                    onClickLabel = if (running) "停止代理" else "启动代理",
                    onClick = onToggle,
                ),
            contentAlignment = Alignment.Center,
        ) {
            LottieIcon(
                rawRes = R.raw.home_start,
                size = StartButtonDefaults.ArtSize,
                zoom = StartButtonDefaults.ArtZoom,
                tint = scheme.inverseOnSurface,
                // 启动中一直飞：动画的长度就是这次启动的长度。停下时回到末帧那张完整的图。
                playing = busy,
                iterations = if (busy) LottieConstants.IterateForever else 1,
                idleProgress = 1f,
                contentDescription = if (running) "停止代理" else "启动代理",
            )
        }
    }
}

/** [StartButton] 的默认规格。 */
object StartButtonDefaults {
    /** 可点区 = 盘子直径。144dp 已经远大于最小可点尺寸。 */
    val TouchSize: Dp = 144.dp

    /**
     * 素材边长。
     *
     * `home_start.json` 的图形占画布约 88%（末帧 449×413 / 512），按画布尺寸画会缩水一圈，
     * 所以画框取 112dp、再用 [ArtZoom] 把那一圈留白放大出去。
     */
    val ArtSize: Dp = 112.dp

    /** 画布补偿：512 / 449 ≈ 1.14。 */
    const val ArtZoom = 1.14f

    /** 盘子有多实：九成。剩下那一成是"毛玻璃"的全部 —— 再透字就浮了。 */
    const val PlateAlpha = 0.92f

    /** 发丝边的浓度。 */
    const val EdgeAlpha = 0.14f
}
