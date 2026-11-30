package com.liomix.virgo.feature.home.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.common.formatBytes
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme

/**
 * 用量：两张并排的小卡，一张一项。
 *
 * ## 为什么从"一张卡两列"改成"两张卡"
 *
 * 一张卡里放两列，读起来是一个整体的两个部分（像"总额 / 剩余"那种比例关系）；而这两项
 * 之间没有关系 —— 一个是已用、一个是总量，各自是一个独立的数。并排两张卡，各自有边、
 * 各自有标题，才读成"两个数"而不是"一个数的两半"。
 *
 * ## 数字为什么拆成"数 + 单位"
 *
 * 读数时先看数（`36.53`），单位只是量纲。把单位降一档、贴着数字的基线放，数字才能在
 * 一百多 dp 宽的卡里放到足够大 —— 整串 `36.53GB` 同字号的话，要么挤，要么小。
 *
 * @param todayUsed 今日用量（字节）
 * @param remaining 本期剩余（字节）
 * @param metered 有没有配额；不限量的订阅剩余那一格说"不限量"
 */
@Composable
fun UsageCard(
    todayUsed: Long,
    remaining: Long,
    modifier: Modifier = Modifier,
    metered: Boolean = true,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.sm),
    ) {
        UsageTile(
            label = "今日用量",
            // 两位小数：这两个数是"看着它变"的，一位小数在 GB 量级下要跑掉 100MB 才动一格。
            value = formatBytes(todayUsed, decimals = 2),
            modifier = Modifier.weight(1f),
        )
        UsageTile(
            label = "本期剩余",
            // 不限量的订阅没有"剩余"可言：说"0B"会让人以为流量用完了。
            value = if (metered) formatBytes(remaining, decimals = 2) else "不限量",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun UsageTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val (number, unit) = splitSize(value)

    Card(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 一枚强调色小竖条代替图标：`material-icons-core` 里没有"用量 / 统计"这类图标，
            // 而两个格子配一个日历一个空白会更怪。竖条给标签一个视觉起点，又与主题色同源。
            Box(
                modifier = Modifier
                    .size(width = 3.dp, height = UsageMarkHeight)
                    .background(scheme.primary, CircleShape),
            )
            Spacer(Modifier.width(Space.xs + Space.xxs))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(Modifier.height(Space.sm))

        Row {
            Text(
                text = number,
                style = MaterialTheme.typography.headlineSmall,
                color = scheme.onSurface,
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(Space.xxs))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.alignByBaseline(),
                )
            }
        }
    }
}

/**
 * 把 `36.53GB` 拆成数字与单位。
 *
 * 单位里可能带空格（`107.6 GB`），所以按"第一串数字"切，而不是按位置切。
 * 没有数字（`不限量`）就整串当数字、不画单位。
 */
private fun splitSize(text: String): Pair<String, String> {
    val match = SizePattern.find(text) ?: return text to ""
    return match.groupValues[1] to match.groupValues[2].trim()
}

private val SizePattern = Regex("^([0-9.]+)\\s*(.*)$")

/** 标签前那枚小竖条的高度。 */
private val UsageMarkHeight: Dp = 14.dp

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun UsageCardPreview() {
    VirgoTheme {
        UsageCard(
            todayUsed = 13L shl 27,
            remaining = 107L shl 30,
            modifier = Modifier.padding(Space.lg),
        )
    }
}
