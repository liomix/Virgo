package com.liomix.virgo.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.model.TunnelMode

/**
 * 规则栏：规则 / 全局 / 直连，三格等宽。
 *
 * 直接复用 [TabBar]：等宽分格、单选语义、以及那枚两条边各走一条弹簧的液体指示器，
 * 组件里都已经有了。这里只换两件事 —— **纯文字项**（模式是字，不是图）与**圆角**。
 *
 * 圆角取 `MaterialTheme.shapes.medium`（16dp）：栏高 44dp，22dp 的圆角在这里正好等于
 * 高度的一半 —— 那条控件会被读成一枚胶囊，而不是一条"有厚度的条"。降一档到 16dp
 * 才留出直边，也才和卡片、按钮的圆角对得上。
 *
 * @param mode 当前模式
 * @param onSelect 点了另一档；真正的切换要过内核，这里只上报意愿
 */
@Composable
fun RuleBar(
    mode: TunnelMode,
    onSelect: (TunnelMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = remember { TunnelMode.entries.map { TabBarItem(label = it.label) } }

    TabBar(
        items = items,
        selectedIndex = mode.ordinal,
        onSelect = { index -> onSelect(TunnelMode.entries[index]) },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Space.xs),
        height = RuleBarDefaults.Height,
        shape = MaterialTheme.shapes.medium,
    )
}

/** [RuleBar] 的默认规格。 */
object RuleBarDefaults {
    /** 栏高：比底栏矮一档 —— 它是页头里的一条控制，不是导航。 */
    val Height: Dp = 44.dp
}
