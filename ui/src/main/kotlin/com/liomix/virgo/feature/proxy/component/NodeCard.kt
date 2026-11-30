package com.liomix.virgo.feature.proxy.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme

/**
 * 一个节点：左边名字，右边延迟。
 *
 * ## 为什么只有一行
 *
 * 之前第二行放协议标签（VLESS / UDP），但在一屏二三十张卡片的列表里，那行信息几乎不参与
 * 决策 —— 挑节点看的是"哪个地区、多快"，协议是选完才关心的事。一行意味着同样的高度能
 * 多放一张卡，名字也不会被小标签挤着折行。
 *
 * ## 延迟的颜色说的是快慢，不是主题
 *
 * 绿（200ms 内）→ 蓝（500ms 内）→ 橙（更慢），没测过是灰的 `—`。取自 `VirgoTheme.colors`
 * 而不是主题色：延迟好坏与用户把色相拖到哪儿无关。数字不带单位 —— 这一行只有它一个数。
 *
 * ## 选中的那一张换底色而不是描边
 *
 * 卡片边缘本来就有一圈发丝边，再叠一圈选中描边，两种线会挤在一起。换成 `primaryContainer`
 * 的实底，一眼能扫到；`semantics` 里同时置上 selected，读屏也知道这一张是当前的。
 *
 * @param node 节点
 * @param title 显示用的名字。可能已经被"节点前缀过滤"去掉了国旗/机场缩写，默认原样显示 [ProxyNode.name]
 * @param onClick 点这张卡切到这个节点；`null` = 不可点（预览、只读场景）
 */
@Composable
fun NodeCard(
    node: ProxyNode,
    modifier: Modifier = Modifier,
    title: String = node.name,
    onClick: (() -> Unit)? = null,
) {
    val selected = node.selected
    val scheme = MaterialTheme.colorScheme

    Card(
        modifier = modifier.semantics { this.selected = selected },
        containerColor = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
        // 选中的那张画实：卡片默认六成浓度，一层带色的半透明压在同样浅的页面底上会被
        // 冲淡到看不出选中；实底才在一列半透明卡里"立"起来。
        containerAlpha = if (selected) 1f else LocalAppearance.current.appearance.cardAlpha,
        // 单行卡给 16dp 的上下留白：48dp 的点击区刚好卡在"能用但偏挤"的边界上，
        // 56dp 才够手指稳稳落进去，也不会让一屏少放太多张。
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.lg),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(Space.sm))
            Text(
                text = delayLabel(node.delay),
                // 比名字大一档：这一行里它是"要比较的那个数"，扫列表时先看的就是它。
                style = MaterialTheme.typography.titleMedium,
                color = delayColor(node.delay),
                maxLines = 1,
                textAlign = TextAlign.Center,
                // 固定宽度的槽位 + 居中：2 位数与 4 位数在同一个位置对齐，扫一列时不必
                // 每张卡都重新找数字在哪儿。
                modifier = Modifier.width(NodeCardDefaults.DelaySlotWidth),
            )
        }
    }
}

/** 有数字就报数字，没有就一条短横线 —— 空着会让人以为是漏画了。 */
internal fun delayLabel(delay: Int?): String = if (delay != null && delay > 0) "$delay" else "—"

/**
 * 延迟的颜色：快 / 中 / 慢 / 未知，四档用四个语义色，不跟主题色相走。
 *
 * 地图上的小圆点与卡片上的数字取的是同一份 —— 同一个节点在两处不该是两种颜色。
 */
@Composable
internal fun delayColor(delay: Int?): Color {
    val semantic = VirgoTheme.colors
    return when {
        delay == null || delay <= 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        delay <= NodeCardDefaults.FastDelayMs -> semantic.running
        delay <= NodeCardDefaults.SlowDelayMs -> semantic.download
        else -> semantic.warning
    }
}

/** [NodeCard] 的默认规格。 */
object NodeCardDefaults {
    /** 200ms 以内算"快"：日常刷网页的体感分界差不多在这里。 */
    const val FastDelayMs = 200

    /** 500ms 以内还能用；再慢就是"连得上但不想用"。 */
    const val SlowDelayMs = 500

    /** 延迟槽位宽度：四位数（9999ms）刚好放得下。 */
    val DelaySlotWidth = 40.dp
}
