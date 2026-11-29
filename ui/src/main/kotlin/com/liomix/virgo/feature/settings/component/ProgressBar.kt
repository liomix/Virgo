package com.liomix.virgo.feature.settings.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.horizontalDrag
import com.liomix.virgo.designsystem.Space

/**
 * 设置项里的进度条：一条胶囊，填充部分按比例上色，读数压在填充的右端。
 *
 * 与常见的「细轨道 + 圆滑块」不同，这里没有滑块 —— 整条都是可拖的区域，
 * 手指按哪儿就是哪儿。滑块在这么窄的一条上只剩几像素的抓手，反而不如整条好点。
 *
 * 读数跟着填充右端走，填充太窄时退回左端改用正文色：数字永远不会被裁成半个。
 *
 * 量程由 [valueRange] 给出，[value] 与 [onValueChange] 都用真实值 —— 页面不必
 * 先归一化再乘回去，百分比文案也由页面自己格式化（文案属于页面，不在这里拼）。
 */
@Composable
fun ProgressBar(
    value: Float,
    onValueChange: (Float) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    contentDescription: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(PillHeight / 2)
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TouchHeight)
            .horizontalDrag { x, width ->
                if (width > 0) {
                    val next = (x / width).coerceIn(0f, 1f)
                    onValueChange(valueRange.start + next * span)
                }
            }
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
            },
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .height(PillHeight)
                .clip(shape)
                .background(colors.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(colors.primary),
            )

            // 读数槽位：定宽、右对齐，位置跟着填充的右端走。
            val fillEnd = maxWidth * fraction
            val labelX = (fillEnd - LabelWidth - Space.md)
                .coerceIn(Space.md, (maxWidth - LabelWidth).coerceAtLeast(Space.md))
            Text(
                text = label,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = labelX)
                    .width(LabelWidth),
                style = MaterialTheme.typography.labelSmall,
                color = if (fillEnd >= LabelWidth + Space.md * 2) colors.onPrimary else colors.onSurfaceVariant,
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

// 视觉上的胶囊 20dp，外面再给 4dp 的上下一共 28dp 触控高度（手指按得准，条子看着还是细的）。
private val PillHeight = 20.dp
private val TouchHeight = 28.dp

/** 读数的固定槽位：「100%」这种最长字样也放得下，右对齐后数字变化时不会左右跳。 */
private val LabelWidth = 44.dp
