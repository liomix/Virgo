package com.liomix.virgo.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.ui.R

/**
 * 刷新按钮：一枚会转的图标，转不转由 [spinning] 决定。
 *
 * ## 为什么动画跟着「正在刷新」，而不是「点了一下」
 *
 * 从「点了一下」出发（点一次播一遍）会得到两个错：请求很快时，动画才刚起，数据已经回来了 ——
 * 用户看到的是「刷新完了它才开始转」；请求很慢时，转完了一圈请求还在跑，按钮已经静止，
 * 反而像卡死了。
 *
 * 所以旋转由真实状态驱动：`spinning = true` 时循环播放，`false` 时停下。动画的长度就是
 * 请求的长度，中间没有需要猜的地方。
 *
 * ## 点击区
 *
 * 图标 20dp，点击区 40dp：卡片右上角那一格不大，但手指要按得准。
 * 没有水波纹 —— 图标自己会转，两层反馈叠在一起显得吵。
 *
 * @param spinning 是否正在刷新。由数据层驱动
 * @param onClick 点击回调
 * @param contentDescription 无障碍描述。图标本身不带文字，读屏需要这一句
 */
@Composable
fun Refresh(
    spinning: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = "刷新",
) {
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(RefreshDefaults.TouchSize)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                // 图标自己会动，不需要再叠一层水波纹。
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        LottieIcon(
            rawRes = R.raw.refresh,
            size = RefreshDefaults.IconSize,
            zoom = RefreshDefaults.IconZoom,
            playing = spinning,
            // 转的时候一直转，停下时回到静止那一帧。
            iterations = if (spinning) LottieConstants.IterateForever else 1,
            idleProgress = 1f,
            contentDescription = contentDescription,
        )
    }
}

/** [Refresh] 的固有规格。 */
object RefreshDefaults {
    /** 点击区边长。低于 40dp 就不好按了，高于 48dp 会把卡片标题行撑高。 */
    val TouchSize = 40.dp

    /** 图标边长。与卡片里的其它装饰图标同档。 */
    val IconSize = 20.dp

    /**
     * 画布留白补偿。
     *
     * `refresh.json` 的图形在画布里是满的（转轴居中、箭头贴边），所以不放大。
     * 如果换一份留白更大的素材，改这一个数就行。
     */
    const val IconZoom = 1f
}
