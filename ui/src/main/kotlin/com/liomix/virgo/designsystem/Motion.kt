package com.liomix.virgo.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing

/**
 * 动效时长与缓动。统一在这里改，避免各页面各写一套 200/300。
 */
object Motion {
    /** 状态点闪烁、按下反馈 */
    const val Fast = 120

    /** 卡片展开、颜色过渡 */
    const val Medium = 220

    /** 页面/弹层进出 */
    const val Slow = 340

    val Standard = FastOutSlowInEasing
    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
}
