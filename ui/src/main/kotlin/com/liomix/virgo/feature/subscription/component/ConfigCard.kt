package com.liomix.virgo.feature.subscription.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.feature.subscription.data.Subscription
import com.liomix.virgo.feature.subscription.data.Traffic
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 一张订阅卡：左边一道抓握点，右边四行信息 —— 名称、来源与更新时间、用量与到期、进度条。
 *
 * ## 信息按「回答什么问题」排
 *
 * 第一行是「这是哪家」；第二行是「它的地址、多久没更新」；第三行是「用了多少、还剩多久」；
 * 进度条把第三行的两个数字画成一眼能读的比例。四行都在回答用户打开这个页面时真正想问的事，
 * 所以卡片可以是高的 —— 高度不是浪费，是少点两次进去看。
 *
 * ## 抓握点为什么在左边
 *
 * 竖着的一列点贴在左缘，相当于「这张卡可以拿起来」的书脊：眼睛从左往右扫，先看到它，
 * 再读内容。放右边会落在 `more`、`刷新` 这类动作按钮的位置上，手指会先去按它。
 *
 * ## 卡片自己不做换位
 *
 * 它只上报「我按在哪儿、被拖了多远」。换位要动的是**列表的数据**，而列表在页面里 ——
 * 一张卡既看不到邻居是谁，也改不动别人的位置。之前的写法（越过半张卡就回调一次
 * `onMove(±1)`）只能一格一格跳，而且位移归零那一帧会瞬移回去，看着像闪了一下。
 *
 * ## 为什么长按才接管
 *
 * 这张卡活在可滚动的列表里。手指一按下就跟着走的话，用户想翻页时只要起点落在卡上，
 * 就会变成拖动这张卡 —— 翻不动，还顺手把它挪了位置。长按之后才接管，两种手势才分得开。
 * 长按的那一下给一次触感反馈：这是「拿起来了」的唯一客观信号，光靠放大 2% 看不出来。
 *
 * ## 拖起来的那张卡不在这张卡里画
 *
 * 它被画在页面根部的浮层里（见 `SubscriptionScreen`）。原因是 `LazyColumn` 的绘制顺序
 * 就是 item 顺序，`zIndex` 在列表里不生效 —— 想让被拖的卡压住下面那张，只能离开列表。
 * 这里的自己会在拖动期间被置为透明，只留一个占位的空档。
 *
 * @param draggable 是否接管长按拖动。浮层里那张副本传 `false`。
 * @param containerAlpha 底色浓度。只有浮动副本会传 `1f`：它压在别的卡上方，
 *   半透明会与下面的卡叠成一条更亮的带子。
 * @param onClick 点卡片本体：打开编辑面板。`null` = 不可点（副本用）。
 * @param onDragStart 长按成立时回调：卡片在窗口里的上沿（px）与自身高度（px）。
 * @param onDrag 每一次位移回调，单位 px，向下为正。**是增量**，累计由调用方做。
 * @param onDragEnd 松手或手势被系统打断。
 */
@Composable
fun ConfigCard(
    subscription: Subscription,
    modifier: Modifier = Modifier,
    draggable: Boolean = true,
    containerAlpha: Float = LocalAppearance.current.appearance.cardAlpha,
    onClick: (() -> Unit)? = null,
    onDragStart: (topInRoot: Float, heightPx: Float) -> Unit = { _, _ -> },
    onDrag: (deltaY: Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
) {
    var topInRoot by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableIntStateOf(0) }
    // 长按成立却原地松手时，clickable 仍会补一次点击（它只认「按下—抬起」，不知道
    // 中间已经换成了拖动手势），结果「长按不拖」也会弹出编辑面板。记一下长按发生的时刻，
    // 紧跟着的那次点击就吞掉；隔得久的正常点击照旧。
    var longPressAt by remember { mutableLongStateOf(0L) }

    // 手势检测器的 key 是 Unit，整段生命周期只装一次。回调因此必须走 rememberUpdatedState：
    // 否则换位后重组出来的新闭包不会被它拿到，`index` 之类会永远停在第一次组合的那份。
    val start by rememberUpdatedState(onDragStart)
    val drag by rememberUpdatedState(onDrag)
    val end by rememberUpdatedState(onDragEnd)
    val haptics = LocalHapticFeedback.current

    val dragModifier = if (draggable) {
        Modifier.pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    longPressAt = System.currentTimeMillis()
                    start(topInRoot, heightPx.toFloat())
                },
                onDrag = { change, amount ->
                    change.consume()
                    drag(amount.y)
                },
                onDragEnd = { end() },
                onDragCancel = { end() },
            )
        }
    } else {
        Modifier
    }

    Card(
        modifier = modifier
            // 位置与高度一起记：落位算的是「卡片中心落在谁身上」，缺了高度就永远算在自己头顶。
            .onGloballyPositioned {
                topInRoot = it.positionInRoot().y
                heightPx = it.size.height
            }
            .then(dragModifier),
        containerAlpha = containerAlpha,
        onClick = onClick?.let { open ->
            {
                if (System.currentTimeMillis() - longPressAt > ClickAfterLongPressMs) open()
            }
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GripDots(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
            Spacer(Modifier.width(Space.md))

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
                    text = subscription.subtitleLine(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(Space.sm))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = subscription.usageLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = subscription.expiryLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (subscription.traffic?.isExpired == true) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                    )
                }

                subscription.traffic?.let { traffic ->
                    Spacer(Modifier.height(Space.sm))
                    TrafficBar(
                        fraction = traffic.fraction(),
                        color = if (traffic.isExpired) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                }

                // 失败原因压在最后一行：数字还是上一次的，得说清楚为什么没更新。
                subscription.error?.let { reason ->
                    Spacer(Modifier.height(Space.xs))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

/**
 * 抓握点：一列三组、每组两个小圆点。
 *
 * 没有用图标 —— 图标集里没有「抓手」，`MoreVert` 是「更多」、`List` 是「列表」，
 * 借来的语义比没有更糟。六个点画出来就十几行，还不会认错。
 */
@Composable
private fun GripDots(color: Color) {
    val radius = 1.5.dp
    Box(
        modifier = Modifier
            .width(10.dp)
            .height(22.dp)
            .drawBehind {
                val r = radius.toPx()
                val columnGap = size.width / 2f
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

/**
 * 用量进度条：一条细轨 + 一段填充。
 *
 * 轨道比填充淡一档而不是用灰：这条线讲的是「同一个量走到哪儿了」，两段应当同色系。
 * 不限量的订阅走满，因为「用不完」在比例上就是满格。
 */
@Composable
private fun TrafficBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(TrafficBarHeight)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(color),
        )
    }
}

private fun Traffic.fraction(): Float = when {
    !hasQuota -> 1f
    total <= 0L -> 0f
    else -> (used.toFloat() / total.toFloat()).coerceIn(0f, 1f)
}

/** 第二行：来源 + 多久没更新。地址太长时中段省略，只留主机名与尾巴。 */
private fun Subscription.subtitleLine(): String {
    val host = hostOf(url)
    val time = relativeTime(updatedAt)
    return listOfNotNull(host, time).joinToString(" · ")
}

/** 第三行左半：已用 / 总量。没有数据时也要说话 —— 空着会让人以为这张卡坏了。 */
private fun Subscription.usageLine(): String {
    val traffic = traffic ?: return if (updatedAt == 0L) "还没更新过" else "用量未知"
    return if (!traffic.hasQuota) {
        "已用 ${formatBytes(traffic.used)} · 不限量"
    } else {
        "${formatBytes(traffic.used)} / ${formatBytes(traffic.total)}"
    }
}

/** 第三行右半：到期日。长期有效或没有用量信息时不占位。 */
private fun Subscription.expiryLine(): String {
    val traffic = traffic ?: return ""
    if (traffic.expireAt <= 0L) return "长期有效"
    return if (traffic.isExpired) "已过期" else formatDate(traffic.expireAt)
}

/** `https://a.b.com/path?x=1` → `a.b.com`；本地文件没有主机名，就说是本地。 */
private fun hostOf(url: String): String? = when {
    url.startsWith("content://") -> "本地文件"
    else -> runCatching { java.net.URI(url).host }.getOrNull()?.takeIf { it.isNotEmpty() }
}

/** 「刚刚 / 12 分钟前 / 2 小时前 / 3 天前」；从没成功过就如实说。 */
private fun relativeTime(at: Long): String {
    if (at <= 0L) return "还没更新"
    val minutes = (System.currentTimeMillis() - at) / 60_000L
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "$minutes 分钟前"
        minutes < 60 * 24 -> "${minutes / 60} 小时前"
        minutes < 60 * 24 * 30 -> "${minutes / (60 * 24)} 天前"
        else -> formatDate(at / 1000L)
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    // 整数就不带小数点：`200 GB` 比 `200.0 GB` 干净。
    val rounded = (value * 10).toLong() / 10.0
    return if (rounded % 1.0 == 0.0) {
        "${rounded.toLong()}${units[unit]}"
    } else {
        String.format(Locale.US, "%.1f%s", rounded, units[unit])
    }
}

private fun formatDate(epochSeconds: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(epochSeconds * 1000L))

/** 用量条的高度。再高就抢了上面三行文字的注意力。 */
private val TrafficBarHeight = 4.dp

/**
 * 长按之后多久内的点击算「长按的尾巴」而不是一次真的点击。
 *
 * 250ms 是「松手到 clickable 补发点击」这段的实测上限；再长就会把用户紧接着的
 * 第二次轻点也吞掉 —— 那一次他是真的想打开编辑。
 */
private const val ClickAfterLongPressMs = 250L
