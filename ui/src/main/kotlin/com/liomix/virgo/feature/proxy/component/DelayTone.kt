package com.liomix.virgo.feature.proxy.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.liomix.virgo.designsystem.VirgoTheme

/**
 * 延迟的四档：快 / 中 / 慢 / 不知道。
 *
 * 分档只在 [delayToneOf] 里做一次。之前档位判断散在 `delayColor` 里 —— 地图要按同一套
 * 档位取色时，要么把阈值抄一份（迟早漂移），要么只能跟着卡片一起翻明暗（地图底色永远
 * 是浅的，翻过去就没法看）。抽成一层之后，颜色有两个出口，档位只有一个。
 */
internal enum class DelayTone { Fast, Normal, Slow, Unknown }

/** 200ms 以内算"快"：日常刷网页的体感分界差不多在这里。 */
private const val FastDelayMs = 200

/** 500ms 以内还能用；再慢就是"连得上但不想用"。 */
private const val SlowDelayMs = 500

/** 延迟 → 档位。`null` 与 `<= 0` 都是"没测过"，不是"0ms"。 */
internal fun delayToneOf(delay: Int?): DelayTone = when {
    delay == null || delay <= 0 -> DelayTone.Unknown
    delay <= FastDelayMs -> DelayTone.Fast
    delay <= SlowDelayMs -> DelayTone.Normal
    else -> DelayTone.Slow
}

/**
 * 卡片上的数字与 tooltip 用的颜色：跟着明暗翻面（夜间那几档要亮起来才看得清）。
 */
@Composable
internal fun DelayTone.color(): Color = when (this) {
    DelayTone.Fast -> VirgoTheme.colors.running
    DelayTone.Normal -> VirgoTheme.colors.download
    DelayTone.Slow -> VirgoTheme.colors.warning
    DelayTone.Unknown -> MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * 地图上的点与 tooltip 用的颜色。
 *
 * 底图有两套（浅底 / 深底），所以点也有两套：浅色那套与卡片上的数字完全相同，
 * 深色那套取夜间语义色的值（浅绿 / 浅蓝 / 浅橙）—— 深底上才亮得起来。
 *
 * @param night 底图是不是深色那一套
 */
internal fun DelayTone.pin(night: Boolean): Color = when (this) {
    DelayTone.Fast -> if (night) Color(0xFF4ADE80) else Color(0xFF1B873F)
    DelayTone.Normal -> if (night) Color(0xFF8AB4FF) else Color(0xFF2563EB)
    DelayTone.Slow -> if (night) Color(0xFFFFB95C) else Color(0xFFB26A00)
    DelayTone.Unknown -> if (night) Color(0xFF9AA6B4) else Color(0xFF6B7885)
}
