package com.liomix.virgo.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.hueSpectrum
import com.liomix.virgo.designsystem.isDark
import kotlin.math.roundToInt

/**
 * 色相条：一条连续的彩虹，按下或拖动选一个 0..360 的色相。
 *
 * 为什么不是几个预设色块：色相是连续量，预设等于告诉用户「只能从这几种里挑」。
 *
 * 轨道铺的就是**主色本身**（同一组 L / C，只有色相在走），所以拇指压住的那个颜色
 * 与选中后真正用到界面上的主色是同一个色 —— 选中前看到的和选中后得到的没有偏差。
 *
 * 形制照 Astro-Liomix 的色相条：24dp 高、6dp 圆角、8×16 的半透明白拇指。
 *
 * 值取整度：360 档比眼睛能分辨的细，滑到头也就 360 次状态变化 —— 亚度的抖动不会让
 * 整套配色每帧重建一次。
 */
@Composable
fun HueSlider(
    hue: Float,
    onHueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = LocalAppearance.current.appearance.mode.isDark()
    val spectrum = remember(dark) { hueSpectrum(dark) }
    // 拇指中心跟着手指走：拇指宽度的半格要从两头扣掉，否则它永远差半个拇指。
    val thumbPx = with(LocalDensity.current) { HueThumbWidth.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(HueBarHeight)
            .clip(RoundedCornerShape(HueBarRadius))
            .background(Brush.horizontalGradient(spectrum))
            .horizontalDrag { x, width ->
                val travel = width - thumbPx
                if (travel > 0f) {
                    val fraction = (x - thumbPx / 2) / travel
                    onHueChange((fraction * 360f).roundToInt().coerceIn(0, 360).toFloat())
                }
            }
            // 读屏把它当一根进度条：报得出当前色相，也报得出范围。
            .semantics {
                contentDescription = "主题色相"
                progressBarRangeInfo = ProgressBarRangeInfo(hue, 0f..360f)
            },
    ) {
        // 拇指走「可走距离」而不是整条宽度，两端的圆角才不会把它吃掉一半。
        val travel = (maxWidth - HueThumbWidth).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = travel * (hue / 360f).coerceIn(0f, 1f))
                .width(HueThumbWidth)
                .height(HueThumbHeight)
                .background(Color.White.copy(alpha = HueThumbAlpha), RoundedCornerShape(HueThumbRadius)),
        )
    }
}

// 色相条：24dp 高、6dp 圆角；拇指 8×16、半透明白 —— 与 Astro 的色相条同形制。
private val HueBarHeight = 24.dp
private val HueBarRadius = 6.dp
private val HueThumbWidth = 8.dp
private val HueThumbHeight = 16.dp
private val HueThumbRadius = 2.dp
private const val HueThumbAlpha = 0.7f
