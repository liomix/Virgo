package com.liomix.virgo.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 延迟的四档：快 / 中 / 慢 / 不知道。
 *
 * 放在设计系统里而不是某个页面旁边，是因为它已经被三处用到：节点卡的数字、地图上的点与
 * tooltip、首页那张节点卡。之前它长在代理页里，首页要用就得反过来依赖代理页 ——
 * 或者各自抄一份阈值，那迟早会漂移成两套"多慢算慢"。
 *
 * 分档只在 [delayToneOf] 里做一次，颜色有两个出口（见 [color] 与 [markColor]）。
 */
enum class DelayTone { Fast, Normal, Slow, Unknown }

/** 200ms 以内算"快"：日常刷网页的体感分界差不多在这里。 */
private const val FastDelayMs = 200

/** 500ms 以内还能用；再慢就是"连得上但不想用"。 */
private const val SlowDelayMs = 500

/** 延迟 → 档位。`null` 与 `<= 0` 都是"没测过"，不是"0ms"。 */
fun delayToneOf(delay: Int?): DelayTone = when {
    delay == null || delay <= 0 -> DelayTone.Unknown
    delay <= FastDelayMs -> DelayTone.Fast
    delay <= SlowDelayMs -> DelayTone.Normal
    else -> DelayTone.Slow
}

/**
 * 卡片上的数字与标签用的颜色：跟着明暗翻面（夜间那几档要亮起来才看得清）。
 */
@Composable
fun DelayTone.markColor(): Color = when (this) {
    DelayTone.Fast -> VirgoTheme.colors.running
    DelayTone.Normal -> VirgoTheme.colors.download
    DelayTone.Slow -> VirgoTheme.colors.warning
    DelayTone.Unknown -> MaterialTheme.colorScheme.onSurfaceVariant
}

/**
 * 数字本身用的颜色，与 [markColor] 的区别只有"未知"那一档。
 *
 * 未知不是状态，是"还没测"：一条横线用弱化的灰，而数字若也是灰就与页面上的说明文字
 * 混成一片。所以未知的数字取正文色 —— 它是数字，只是还不知道是多少。
 */
@Composable
fun DelayTone.valueColor(): Color = when (this) {
    DelayTone.Unknown -> MaterialTheme.colorScheme.onSurface
    else -> markColor()
}

/**
 * 固定底色上的标记（地图的点、挂在点上的 tooltip）用的颜色：**不跟明暗翻面**。
 *
 * 底图的海陆是两套固定色值（浅色一套、深色一套），所以标记也要两套 —— 夜间那套语义色
 * （浅绿 / 浅蓝 / 浅橙）才是深底上看得见的；反过来浅底上要用白天的深色值。
 *
 * @param night 底是深色那一套吗
 */
fun DelayTone.markColor(night: Boolean): Color = when (this) {
    DelayTone.Fast -> if (night) Color(0xFF4ADE80) else Color(0xFF1B873F)
    DelayTone.Normal -> if (night) Color(0xFF8AB4FF) else Color(0xFF2563EB)
    DelayTone.Slow -> if (night) Color(0xFFFFB95C) else Color(0xFFB26A00)
    DelayTone.Unknown -> if (night) Color(0xFF9AA6B4) else Color(0xFF6B7885)
}
