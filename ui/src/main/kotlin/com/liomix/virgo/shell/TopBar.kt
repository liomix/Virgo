package com.liomix.virgo.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoIcons

/**
 * 顶栏：可选返回键 + 居中标题 + 右侧动作。
 *
 * 只有**二级页面**用它，而且是由页面自己放进 `BaseScreenLayout(header = …)` 的插槽里 ——
 * 布局层不认识顶栏，页面想要就要、不想要就没有。顶级页面的身份由底栏表达，
 * 顶上再来一条标题只是把同一件事说了两遍。
 *
 * ## 标题为什么居中在「屏幕中线」
 *
 * 常见的三段式（返回键 + 标题 `weight(1f)` + 动作）里，标题居中于**剩下的空间**：
 * 右侧多放一个图标，标题就被推向左边；换个页面，标题的横坐标就变了。
 *
 * 这里把标题钉死在栏的中线上，两侧按「较宽的那一侧」对称留白，动作再多也不挪位置 ——
 * 代价只是标题可用的宽度变窄，太长就省略。要拿到两侧的真实宽度只能先量再摆，
 * 所以用 [SubcomposeLayout]：动作是调用方给的 slot，组合之前没人知道它有多宽。
 *
 * ## 不吃状态栏 inset、也不铺毛玻璃
 *
 * 状态栏由页面骨架统一让出（见 `BaseScreenLayout`），顶栏只负责自己那 56dp。
 * 背景用实色而不是毛玻璃：骨架里顶栏与内容是上下排布，内容**滚不过去**，
 * 模糊没有可模糊的东西。要让内容从栏下穿过，得把骨架改成叠加层 —— 那是另一件事，
 * 等真有长列表页面需要那层朦胧感再做，现在做只是空转。
 *
 * @param title 单行标题，过长省略
 * @param onBackClick 返回回调；`null` 时不显示返回键
 * @param actions 右侧动作区，放几个都行
 */
@Composable
fun TopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme

    SubcomposeLayout(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .height(Dimens.topBarHeight),
    ) { constraints ->
        val width = constraints.maxWidth

        val backPlaceable = onBackClick?.let { onClick ->
            subcompose(BackSlot) {
                IconButton(onClick = onClick) {
                    Icon(
                        imageVector = VirgoIcons.Back,
                        contentDescription = "返回",
                        tint = colors.onBackground,
                    )
                }
            }.first().measure(Constraints())
        }

        val actionsPlaceable = subcompose(ActionsSlot) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Space.xs),
                verticalAlignment = Alignment.CenterVertically,
                content = actions,
            )
        }.first().measure(Constraints(maxWidth = width))

        // 两侧较宽的一侧决定对称留白：左侧没有返回键时只看右侧，标题依旧在正中。
        val sideWidth = maxOf(backPlaceable?.width ?: 0, actionsPlaceable.width)
        val titleWidth = (width - sideWidth * 2).coerceAtLeast(0)

        val titlePlaceable = subcompose(TitleSlot) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }.first().measure(Constraints(minWidth = titleWidth, maxWidth = titleWidth))

        val height = maxOf(
            backPlaceable?.height ?: 0,
            actionsPlaceable.height,
            titlePlaceable.height,
        ).coerceAtMost(constraints.maxHeight)

        layout(width, height) {
            // 返回键贴左、动作贴右，都垂直居中。
            backPlaceable?.place(0, (height - backPlaceable.height) / 2)
            actionsPlaceable.place(
                width - actionsPlaceable.width,
                (height - actionsPlaceable.height) / 2,
            )
            // 标题恒在栏的中线上：这个等式与两侧内容宽度无关。
            titlePlaceable.place((width - titleWidth) / 2, (height - titlePlaceable.height) / 2)
        }
    }
}

/** [SubcomposeLayout] 的三个槽位标识。 */
private object BackSlot
private object TitleSlot
private object ActionsSlot
