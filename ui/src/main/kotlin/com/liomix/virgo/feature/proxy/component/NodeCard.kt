package com.liomix.virgo.feature.proxy.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * 一个节点：左边两行（名字 / 协议标签），右边一列延迟。
 *
 * ## 为什么延迟要跨着两行居中
 *
 * 名字那一行与标签那一行合起来才是"这个节点"。延迟挂在第一行右侧会读成"名字的附属"，
 * 而且卡片高度一变，它就跟着往上飘。让它对着整块左侧内容垂直居中，才是"这个节点有多快"。
 *
 * ## 为什么是两行
 *
 * 一屏要扫十几二十个节点，卡片越高看得越少。第一行给"叫什么"，第二行给"是什么协议、
 * 走什么传输"—— 这两件事刚好是选节点时唯一要看的两组信息，再多一行就是给不需要解释的
 * 东西加解释。
 *
 * ## 延迟的颜色说的是快慢，不是主题
 *
 * 绿（200ms 内）→ 蓝（500ms 内）→ 橙（更慢），没测过是灰的 `—`。
 * 取自 `VirgoTheme.colors` 而不是主题色：延迟好坏与用户把色相拖到哪儿无关。
 * 数字不带单位 —— 这一行只有它一个数，`ms` 是多余的三个字符。
 *
 * ## 标签是配置里的事实
 *
 * [ProxyNode.tags] 在解析阶段就由 `type` / `udp` / `xudp` / `network` 算好，
 * 这里只负责画。没写 `udp: true` 的节点不会有 UDP 标签 —— 不猜。
 *
 * ## 选中的那一张换底色而不是描边
 *
 * 卡片边缘本来就有一圈发丝边，再叠一圈选中描边，两种线会挤在一起。换成 `primaryContainer`
 * 的实底，一眼能扫到；`semantics` 里同时置上 selected，读屏也知道这一张是当前的。
 *
 * @param node 节点
 * @param onClick 点这张卡切到这个节点；`null` = 不可点（预览、只读场景）
 */
@Composable
fun NodeCard(
    node: ProxyNode,
    modifier: Modifier = Modifier,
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
        // 上下比左右收得更多：两行内容本身就很紧凑，再留 12 会让名字那一行悬在卡片中间。
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.sm),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (node.tags.isNotEmpty()) {
                    Spacer(Modifier.height(NodeCardDefaults.TagRowGap))
                    Row(horizontalArrangement = Arrangement.spacedBy(NodeCardDefaults.TagGap)) {
                        node.tags.forEach { tag -> TagChip(text = tag, selected = selected) }
                    }
                }
            }

            Spacer(Modifier.width(Space.sm))
            Text(
                text = delayLabel(node.delay),
                // 比名字大一档：它是"要比较的那个数"，扫列表时先看的就是它。
                style = MaterialTheme.typography.titleMedium,
                color = delayColor(node.delay),
                maxLines = 1,
                textAlign = TextAlign.Center,
                // 固定宽度的槽位 + 居中：2 位数与 4 位数在同一个位置对齐，扫一列时不必
                // 每张卡都重新找小数点在哪儿。纵向由 Row 的 CenterVertically 对着
                // 左边那两行居中 —— 不是只对着名字那一行。
                modifier = Modifier.width(NodeCardDefaults.DelaySlotWidth),
            )
        }
    }
}

/** 第二行的标签：一块很淡的底 + 一行小字。 */
@Composable
private fun TagChip(text: String, selected: Boolean) {
    val scheme = MaterialTheme.colorScheme

    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        // 选中的卡上，标签也跟着换色调：底色是主色的 12%（在 primaryContainer 上刚好
        // 透出一层同色），字用 onPrimaryContainer —— 它在浅色主题是深一档的同色，
        // 在深色主题是亮一档的同色，两种模式下都压在 4:1 以上。
        color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(NodeCardDefaults.TagRadius))
            .background(
                if (selected) {
                    scheme.primary.copy(alpha = NodeCardDefaults.TagSelectedAlpha)
                } else {
                    scheme.surfaceContainerHighest
                },
            )
            .padding(
                horizontal = NodeCardDefaults.TagHorizontalPadding,
                vertical = NodeCardDefaults.TagVerticalPadding,
            ),
    )
}

/** 有数字就报数字，没有就一条短横线 —— 空着会让人以为是漏画了。 */
private fun delayLabel(delay: Int?): String = if (delay != null && delay > 0) "$delay" else "—"

/** 延迟的颜色：快 / 中 / 慢 / 未知，四档用四个语义色，不跟主题色相走。 */
@Composable
private fun delayColor(delay: Int?): Color {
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

    /** 两行之间的间距：贴着名字那一行，但又不至于黏成一句。 */
    val TagRowGap = Space.xs

    /** 标签之间的间距。 */
    val TagGap = Space.xs

    /** 标签圆角：小到不会读成按钮，大到不像一个方框。 */
    val TagRadius = 5.dp

    /** 延迟槽位宽度：放得下四位数（9999ms）再加一点余量。 */
    val DelaySlotWidth = 46.dp

    /** 选中卡上标签的底：主色淡到透出底色，又不至于把字压没。 */
    const val TagSelectedAlpha = 0.12f

    val TagHorizontalPadding = Space.xs + Space.xxs
    val TagVerticalPadding = 1.dp
}
