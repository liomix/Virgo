package com.liomix.virgo.feature.home.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.delayToneOf
import com.liomix.virgo.designsystem.valueColor
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.model.TunnelMode

/**
 * 首页顶上的节点卡：走的是哪个节点，以及三个随时要看的读数。
 *
 * ## 为什么是一张卡、三列等宽
 *
 * 这三个数（延迟 / 速率 / 模式）没有主次，都是"打开就扫一眼"的东西。三列等宽 + 上下两行
 * （小字标签、大字数值）让它们读起来是一组读数，而不是三段说明文字；等宽也保证了换节点名
 * 长短不同时，三列的落点不会跟着动。
 *
 * ## 标题为什么居中
 *
 * 节点名是这张卡唯一"有名字"的东西，它居中压在上面，下面三列才有了被统领的对象。
 * 靠左会让它读成第一列的标题。
 *
 * @param nodeName 节点名（原样显示，前缀过滤是代理页的事，这里要认得出是哪一个）
 * @param delay 延迟（毫秒）；`null` = 还没测过，显示一条短横线
 * @param mode 代理模式，显示成「规则模式 / 全局模式 / 直连模式」
 * @param speed 实时速率；`null` = 没有数据源（内核的实时统计还没接进来）
 */
@Composable
fun HomeNodeCard(
    nodeName: String,
    delay: Int?,
    mode: TunnelMode,
    modifier: Modifier = Modifier,
    speed: String? = null,
) {
    val scheme = MaterialTheme.colorScheme

    Card(
        modifier = modifier,
        // 分隔线要顶到卡片两边，所以内边距交给每一段自己给。
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(
            text = nodeName,
            style = MaterialTheme.typography.titleLarge,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.lg, vertical = Space.lg),
        )

        HorizontalDivider(
            thickness = 1.dp,
            color = scheme.outlineVariant.copy(alpha = DividerAlpha),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Space.sm, vertical = Space.md),
        ) {
            Reading(
                label = "延迟",
                value = delay?.let { "${it}ms" } ?: "—",
                // 延迟的数字与节点卡、地图上的点是同一套档位色（见 DelayTone）。
                valueColor = delayToneOf(delay).valueColor(),
                modifier = Modifier.weight(1f),
            )
            Reading(
                label = "实时速率",
                value = speed ?: "—",
                modifier = Modifier.weight(1f),
            )
            Reading(
                label = "模式",
                value = "${mode.label}模式",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 一列读数：上面一行小字说是什么，下面一行大字说多少。 */
@Composable
private fun Reading(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 分隔线的浓度：够分上下两段，又不至于把卡片切成两块。 */
private const val DividerAlpha = 0.6f

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeNodeCardPreview() {
    VirgoTheme {
        HomeNodeCard(
            nodeName = "香港 01",
            delay = 10,
            mode = TunnelMode.Rule,
            modifier = Modifier.padding(Space.lg),
        )
    }
}
