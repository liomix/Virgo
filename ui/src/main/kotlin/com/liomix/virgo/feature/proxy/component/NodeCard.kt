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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme

/**
 * 一个节点：第一行名字 + 延迟，第二行是协议标签。
 *
 * ## 为什么是两行
 *
 * 一屏要扫十几二十个节点，卡片越高看得越少。第一行给"叫什么、多快"，第二行给"是什么协议、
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
        // 上下比左右收一点：两行内容，纵向留 16 会显得两张卡离得很远。
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.md),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = node.name,
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(Space.sm))
            Text(
                text = delayLabel(node.delay),
                style = MaterialTheme.typography.labelLarge,
                color = delayColor(node.delay),
                maxLines = 1,
            )
        }

        if (node.tags.isNotEmpty()) {
            Spacer(Modifier.height(NodeCardDefaults.TagRowGap))
            Row(horizontalArrangement = Arrangement.spacedBy(NodeCardDefaults.TagGap)) {
                node.tags.forEach { tag -> TagChip(tag) }
            }
        }
    }
}

/** 第二行的标签：一块很淡的底 + 一行小字。 */
@Composable
private fun TagChip(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(NodeCardDefaults.TagRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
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

    val TagHorizontalPadding = Space.xs + Space.xxs
    val TagVerticalPadding = 1.dp
}
