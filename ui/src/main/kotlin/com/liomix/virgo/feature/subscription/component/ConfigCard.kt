package com.liomix.virgo.feature.subscription.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.feature.subscription.data.Subscription
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 一张订阅卡：名字、用量、期限，右侧一道抓握点。
 *
 * ## 上下拖动为什么是「长按再拖」
 *
 * 这张卡活在可滚动的列表里。手指一按下就跟着走的话，用户想翻页时只要起点落在卡上，
 * 就会变成拖动这张卡 —— 翻不动，还顺手把它挪了位置。长按之后才接管，两种手势才分得开，
 * 这也是系统列表重排的通行做法。
 *
 * 拖动过程中卡片跟着手指走；越过半张卡的高度就通知外面换位（[onMove]），并把位移归零 ——
 * 换位由列表负责（它才知道邻居是谁），这里只管「我拖到哪儿了」。
 *
 * @param onMove 需要换位时回调：`-1` 上移一位，`+1` 下移一位
 */
@Composable
fun ConfigCard(
    subscription: Subscription,
    modifier: Modifier = Modifier,
    onMove: (Int) -> Unit = {},
) {
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }
    var heightPx by remember { mutableIntStateOf(0) }

    Card(
        modifier = modifier
            .zIndex(if (dragging) 1f else 0f)
            .onSizeChanged { heightPx = it.height }
            .graphicsLayer {
                translationY = dragOffset
                if (dragging) {
                    scaleX = DragScale
                    scaleY = DragScale
                }
            }
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragging = true },
                    onDrag = { change, amount ->
                        change.consume()
                        dragOffset += amount.y
                        // 半张卡多一点的行程：太少会误换位，太多要拖到屏幕外才动。
                        val threshold = heightPx * SwapThreshold
                        when {
                            dragOffset > threshold -> {
                                onMove(1)
                                dragOffset = 0f
                            }

                            dragOffset < -threshold -> {
                                onMove(-1)
                                dragOffset = 0f
                            }
                        }
                    },
                    onDragEnd = {
                        dragging = false
                        dragOffset = 0f
                    },
                    onDragCancel = {
                        dragging = false
                        dragOffset = 0f
                    },
                )
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subscription.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Space.xxs))
                Text(
                    text = subscription.trafficLine(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                subscription.expiryLine()?.let { line ->
                    Spacer(Modifier.height(Space.xxs))
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (subscription.traffic?.isExpired == true) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                // 失败原因压在最后一行：数字还是上一次的，得说清楚为什么没更新。
                subscription.error?.let { reason ->
                    Spacer(Modifier.height(Space.xxs))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.width(Space.md))
            GripDots(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
        }
    }
}

/**
 * 抓握点：两列三行的小圆点。
 *
 * 没有用图标 —— 图标集里没有「抓手」，`MoreVert` 是「更多」、`List` 是「列表」，
 * 借来的语义比没有更糟。六个点画出来就十行，还不会认错。
 */
@Composable
private fun GripDots(color: androidx.compose.ui.graphics.Color) {
    val radius = 1.5.dp
    Box(
        modifier = Modifier
            .width(14.dp)
            .height(20.dp)
            .drawBehind {
                val r = radius.toPx()
                val columnGap = size.width / 3f
                val rowGap = size.height / 4f
                for (row in 1..3) {
                    for (column in 1..2) {
                        drawCircle(
                            color = color,
                            radius = r,
                            center = Offset(columnGap * column, rowGap * row),
                        )
                    }
                }
            },
    )
}

/** 拖到哪儿算换位：略多于半张卡，手抖不会误触。 */
private const val SwapThreshold = 0.55f

/** 拖动时略微放大：卡从列表里「拿起来」了。 */
private const val DragScale = 1.02f

/** 用量那一行。没有数据时也要说话 —— 空着会让人以为这张卡坏了。 */
private fun Subscription.trafficLine(): String {
    // 具体原因交给下面那行 error 说，这里只交代「数字是多少」——
    // 两行都写「服务端没返回」就成了同一句话说两遍。
    val traffic = traffic ?: return if (updatedAt == 0L) "还没更新过" else "用量未知"
    return if (!traffic.hasQuota) {
        "不限量 · 已用 ${formatBytes(traffic.used)}"
    } else {
        "剩余 ${formatBytes(traffic.remaining)} / ${formatBytes(traffic.total)}"
    }
}

/** 期限那一行；没有期限信息就不占一行。 */
private fun Subscription.expiryLine(): String? {
    val traffic = traffic ?: return null
    if (traffic.expireAt <= 0L) return "长期有效"
    val date = formatDate(traffic.expireAt)
    return if (traffic.isExpired) "$date 已过期" else "$date 到期"
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    return if (unit == 0) "$bytes B" else String.format(Locale.US, "%.1f %s", value, units[unit])
}

private fun formatDate(epochSeconds: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(epochSeconds * 1000L))
