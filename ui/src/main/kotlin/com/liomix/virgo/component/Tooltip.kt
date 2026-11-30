package com.liomix.virgo.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Space

/**
 * 小标签：挂在某个东西旁边，说清"这是谁"。
 *
 * 只有一层浅色底与一行字，没有箭头、没有指向线 —— 位置本身就在说话（它贴着谁，
 * 就是在说谁），再加一个三角反而把容器画成了对话气泡。
 *
 * ## 底色是强调色的"极淡版"，不是灰
 *
 * 调用方给的 [accent] 同时决定两件事：底 = 这个颜色的 12% 兑上**当前最浅的那层容器色**，
 * 字 = 这个颜色本身。兑白在浅色下正好，深色下会留一块白斑 —— 所以兑的是
 * `surfaceContainerLowest`：浅色下它就是白，深色下它是近黑。
 * 于是标签和它指着的东西是同一个色调，读起来是一组；而底色足够浅，深色的字都压在
 * 4:1 以上（浅灰那一档也刚好过线）。用中性灰做底会丢掉这层联系，用强调色做底又会
 * 让字糊在里面 —— 一头一尾都不对。
 *
 * @param text 主文案
 * @param accent 强调色：点、线、状态是什么颜色，这里就传什么颜色
 * @param detail 附在右边的小字（延迟、数量一类）；`null` 表示没有
 */
@Composable
fun Tooltip(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    detail: String? = null,
) {
    val background = accent.copy(alpha = TooltipTintAlpha)
        .compositeOver(MaterialTheme.colorScheme.surfaceContainerLowest)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(TooltipRadius),
        color = background,
        contentColor = accent,
        shadowElevation = TooltipElevation,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // `fill = false`：名字短的时候不要让多余的宽度把 detail 顶到右边去。
                modifier = Modifier.weight(1f, fill = false),
            )
            if (detail != null) {
                Spacer(Modifier.width(Space.xs))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    // 与主文案同色、降一点浓度：它是补充，不是第二个标题。
                    color = accent.copy(alpha = TooltipDetailAlpha),
                    maxLines = 1,
                )
            }
        }
    }
}

/** 底色浓度：强调色兑到 88% 的白。再淡就与底图分不开，再浓就压住字。 */
private const val TooltipTintAlpha = 0.12f

/** 右侧小字的浓度。 */
private const val TooltipDetailAlpha = 0.72f

private val TooltipRadius = 12.dp
private val TooltipElevation = 6.dp
