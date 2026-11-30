package com.liomix.virgo.feature.home.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.common.formatBytes
import com.liomix.virgo.component.Card
import com.liomix.virgo.data.model.TrafficSpeed
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.designsystem.delayToneOf
import com.liomix.virgo.designsystem.valueColor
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
 * 三列的数值区都定高 [ValueHeight]：速率那一列装的是"↑12KB ↓340KB"这种小字，其余两列是
 * 大字；不定高的话中间那列会把整行压矮，三列的基线就错开了。
 *
 * ## 标题为什么居中
 *
 * 节点名是这张卡唯一"有名字"的东西，它居中压在上面，下面三列才有了被统领的对象。
 * 靠左会让它读成第一列的标题。
 *
 * @param nodeName 节点名（已按设置过滤过前缀）
 * @param delay 延迟（毫秒）；`null` = 还没测过，显示一条短横线
 * @param mode 代理模式，显示成「规则模式 / 全局模式 / 直连模式」
 * @param speed 此刻的上下行速率；没在跑时是 [TrafficSpeed.Idle]
 */
@Composable
fun HomeNodeCard(
    nodeName: String,
    delay: Int?,
    mode: TunnelMode,
    modifier: Modifier = Modifier,
    speed: TrafficSpeed = TrafficSpeed.Idle,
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
            Reading(label = "延迟", modifier = Modifier.weight(1f)) {
                Text(
                    text = delay?.let { "${it}ms" } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                    // 与节点卡、地图上的点是同一套档位色（见 DelayTone）。
                    color = delayToneOf(delay).valueColor(),
                    maxLines = 1,
                )
            }

            Reading(label = "实时速率", modifier = Modifier.weight(1f)) {
                SpeedValue(speed = speed)
            }

            Reading(label = "模式", modifier = Modifier.weight(1f)) {
                Text(
                    text = "${mode.label}模式",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 一列读数：上面一行小字说是什么，下面一块等高的区域放数值。 */
@Composable
private fun Reading(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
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
        Box(modifier = Modifier.height(ValueHeight), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * 速率：`↑12KB ↓340KB`。
 *
 * 两个箭头分别用上下行的语义色（上传紫、下载蓝），与流量方向那一套色一致 ——
 * 一眼能分出哪个是下载。
 *
 * 没有流量时显示 `↑0B ↓0B` 而不是一条短横线：这两个数**一直是数**，0 就是 0。
 * 短横线该留给"不知道"（比如没测过的延迟），而不是用来表示"这一秒没动"。
 */
@Composable
private fun SpeedValue(speed: TrafficSpeed) {
    val colors = VirgoTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "↑${formatBytes(speed.upload)}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.upload,
            maxLines = 1,
        )
        Spacer(Modifier.width(Space.xxs))
        Text(
            text = "↓${formatBytes(speed.download)}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.download,
            maxLines = 1,
        )
    }
}

/** 分隔线的浓度：够分上下两段，又不至于把卡片切成两块。 */
private const val DividerAlpha = 0.6f

/** 数值区的高度：与 `titleMedium` 的行高一致，三列的基线才对得齐。 */
private val ValueHeight = 24.dp

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeNodeCardPreview() {
    VirgoTheme {
        HomeNodeCard(
            nodeName = "香港 01",
            delay = 10,
            mode = TunnelMode.Rule,
            speed = TrafficSpeed(upload = 12 * 1024, download = 340 * 1024),
            modifier = Modifier.padding(Space.lg),
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun HomeNodeCardIdlePreview() {
    VirgoTheme {
        HomeNodeCard(
            nodeName = "香港 01",
            delay = null,
            mode = TunnelMode.Rule,
            modifier = Modifier.padding(Space.lg),
        )
    }
}
