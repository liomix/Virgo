package com.liomix.virgo.feature.proxy.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.GlassStyle
import com.liomix.virgo.component.glass
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.model.ProxySort

/**
 * 排序条：默认 / 名称 / 延迟，三格等宽。
 *
 * ## 为什么不做成下拉菜单
 *
 * 排序只有三档，且用户会来回切着比（按延迟看完想看回原顺序）。三个词摊在屏幕上，
 * 一次点击就到位；塞进菜单要"点开 → 找到 → 点中"三步，还要在菜单里记住当前是哪档。
 *
 * ## 为什么与顶栏长得不一样
 *
 * 顶栏是"页面里的另一种页面"（模式决定整页语义），用大字 + 液体指示器；
 * 排序是"这页的一个控件"，收进一枚凹槽、三格等宽、选中那格浮起来一层。
 * 两处都做成标签栏，第二眼就分不清哪个是模式、哪个是排序。
 *
 * @param sort 当前排序
 * @param onSelect 点了另一档；排序只是本页的显示顺序，不写盘、不发请求
 */
@Composable
fun ProxySortBar(
    sort: ProxySort,
    onSelect: (ProxySort) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = CircleShape
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Space.xs)
            .height(ProxySortBarDefaults.Height)
            // 凹槽层：压在页面底色上；选中的那一格再浮起一档，才读成"里面还有一层"。
            .glass(GlassStyle.inset(), shape)
            .padding(ProxySortBarDefaults.Inset)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProxySort.entries.forEach { item ->
            val selected = item == sort
            val background by animateColorAsState(
                targetValue = if (selected) colors.surfaceContainerHighest else Color.Transparent,
                animationSpec = tween(Motion.Fast),
                label = "sortBackground",
            )
            val tint by animateColorAsState(
                targetValue = if (selected) colors.primary else colors.onSurfaceVariant,
                animationSpec = tween(Motion.Fast),
                label = "sortTint",
            )
            // 水波纹被 `clip(shape)` 收进这一格：它落在圆角内，不会漫到隔壁那格上。
            val interaction = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(shape)
                    .background(background)
                    .selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        role = Role.RadioButton,
                        onClick = {
                            // 再点一次当前项不该重排一遍（列表会白闪一次动画）。
                            if (!selected) onSelect(item)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = tint,
                    maxLines = 1,
                )
            }
        }
    }
}

/** [ProxySortBar] 的默认规格。 */
object ProxySortBarDefaults {
    /** 条高：36dp —— 比一颗按钮矮，比一行文字高，手指仍点得准。 */
    val Height: Dp = 36.dp

    /** 凹槽内缩：选中那格与边上留 3dp，底座才透得出来。 */
    val Inset: Dp = 3.dp
}
