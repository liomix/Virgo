package com.liomix.virgo.common

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.liomix.virgo.designsystem.Haptic

/**
 * 震动：把设计系统的 [Haptic] 梯度落到平台的 `performHapticFeedback` 上。
 *
 * ## 为什么包一层
 *
 * 直接在各处写 `performHapticFeedback(HapticFeedbackConstants.XXX)` 有三个问题：
 * 一是同一个语义在不同页面会挑到不同常量，手感慢慢就分叉了；二是拿不到 `View`
 * 的人（比如一个 Modifier 工厂）没法写；三是系统关掉触感反馈时要记得判断 —— 忘了就
 * 会在「明明关了」的机器上震。
 *
 * 这里只做一件事：语义 → 常量，并且尊重系统开关。
 *
 * ## 为什么不用 Compose 的 `LocalHapticFeedback`
 *
 * 它只有两种类型（长按、文本选择），表达不了「轻响一下」。平台常量里
 * `CLOCK_TICK` 那一档才是下拉拉满该有的手感。
 *
 * ## 用法
 *
 * ```kotlin
 * val shaker = rememberShaker()
 * shaker.shake(Haptic.Tick)
 * ```
 */
@Composable
fun rememberShaker(): Shaker {
    val view = LocalView.current
    // View 在整个 Activity 生命周期里不变，记一次就够 —— 每次重组都新建会让
    // 调用方那些 remember(key = shaker) 的 effect 全部重启。
    return remember(view) { Shaker(view) }
}

/** 震动的执行者。只持有 View，没有状态，可以安全地在任何回调里用。 */
@Immutable
class Shaker internal constructor(private val view: View) {

    /**
     * 震一下。
     *
     * 系统里把触感反馈关掉时直接返回：`performHapticFeedback` 在部分机型上仍会给出
     * 一个很轻的回馈，用户的设置就成了「看起来生效、其实没有」。
     */
    fun shake(strength: Haptic) {
        if (!view.isHapticFeedbackEnabled) return
        view.performHapticFeedback(strength.toPlatformConstant())
    }
}

/**
 * 语义 → 平台常量。
 *
 * 这三档是 Android 上区分度最好的三个：`CLOCK_TICK` 是「指针走了一格」的极轻一下，
 * `VIRTUAL_KEY` 是打字键的反馈，`LONG_PRESS` 最长、最钝 —— 正好对应从轻到重。
 *
 * 不用 `CONTEXT_CLICK`：它在部分 ROM 上被做成和长按一样重，重档就没了层次。
 */
private fun Haptic.toPlatformConstant(): Int = when (this) {
    Haptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
    Haptic.Soft -> HapticFeedbackConstants.VIRTUAL_KEY
    Haptic.Firm -> HapticFeedbackConstants.LONG_PRESS
}
