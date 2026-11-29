package com.liomix.virgo.feature.proxy.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import java.util.Locale

/**
 * 一个节点：左边名字与协议，右边延迟。
 *
 * ## 一行而不是两行卡
 *
 * 一屏要读十几二十个节点，卡片越高能看的越少。名字与协议上下两行已经够把"这是什么"
 * 说清楚，再多一行说明就是给一个不需要解释的东西加解释。
 *
 * ## 延迟按快慢上色
 *
 * 绿色 = 能用（200ms 内），琥珀 = 慢但在（500ms 内），错误色 = 基本不可用。
 * 颜色取自 `VirgoTheme.colors` 而不是主题色：延迟的好坏与用户把色相拖到哪儿无关 ——
 * 玫红主题里"最快的节点"不该是玫红的。
 *
 * 没测过（`delay == null`）画一个灰底 `—`：它不是 0ms，不能排在最前，也不能画成绿色。
 *
 * ## 选中的那一张换底色而不是描边
 *
 * 卡片边缘本来就有一圈发丝边（见 [com.liomix.virgo.component.GlassStyle]），再叠一圈
 * 选中描边，两种线会挤在一起。换成 `primaryContainer` 底色 + 右侧一枚勾，一眼能扫到。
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

    Card(
        modifier = modifier,
        containerColor = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        // 选中的那张画实：卡片默认是六成浓度，一层带色的半透明压在同样浅的页面底上
        // 会被冲淡到看不出选中；实底才在一列半透明卡里"立"起来。
        containerAlpha = if (selected) 1f else LocalAppearance.current.appearance.cardAlpha,
        // 上下比左右收一点：一行主信息 + 一行小字，纵向留 16 会显得两张卡离得很远。
        contentPadding = PaddingValues(horizontal = Space.lg, vertical = Space.md),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (node.type.isNotBlank()) {
                    Spacer(Modifier.height(Space.xxs))
                    Text(
                        text = node.type.uppercase(Locale.US),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Spacer(Modifier.width(Space.md))
            DelayBadge(delay = node.delay)

            if (selected) {
                Spacer(Modifier.width(Space.xs))
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "当前节点",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(NodeCardDefaults.CheckSize),
                )
            }
        }
    }
}

/**
 * 延迟徽章：一块圆角小底 + 一个数。
 *
 * 底色用「柔和档」、字用「实色档」，同色系两层：与订阅卡那条用量进度条是同一种做法，
 * 一屏里所有"数值"读起来才是一套语言。
 */
@Composable
private fun DelayBadge(delay: Int?) {
    val semantic = VirgoTheme.colors
    val scheme = MaterialTheme.colorScheme

    val (background, content) = when {
        delay == null || delay <= 0 -> scheme.surfaceContainerHighest to scheme.onSurfaceVariant
        delay <= NodeCardDefaults.FastDelayMs -> semantic.runningSoft to semantic.running
        delay <= NodeCardDefaults.SlowDelayMs -> semantic.warningSoft to semantic.warning
        else -> scheme.errorContainer to scheme.error
    }

    Text(
        text = if (delay != null && delay > 0) "${delay}ms" else "—",
        style = MaterialTheme.typography.labelMedium,
        color = content,
        maxLines = 1,
        modifier = Modifier
            .clip(CircleShape)
            .background(background)
            .padding(horizontal = Space.sm, vertical = Space.xxs),
    )
}

/** [NodeCard] 的默认规格。 */
object NodeCardDefaults {
    /** 200ms 以内算"快"：日常刷网页的体感分界差不多在这里。 */
    const val FastDelayMs = 200

    /** 500ms 以上算"慢"：已经能感觉到等，但还连得上。 */
    const val SlowDelayMs = 500

    /** 勾的大小：与正文同高，不抢名字。 */
    val CheckSize: Dp = 18.dp
}
