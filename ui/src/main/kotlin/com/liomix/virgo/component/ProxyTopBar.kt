package com.liomix.virgo.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.model.TunnelMode

/**
 * 代理页顶栏：规则 / 全局 / 直连，三格等宽的纯文字标签。
 *
 * ## 为什么复用 [TabBar]，而不是另写一条分段控件
 *
 * 它要的东西 [TabBar] 已经全有了：等宽分格、`selectableGroup` 的单选语义、
 * 以及那枚「两条边各走一条弹簧」的液体指示器。为三个词再抄一遍几何，只会多出一份
 * 迟早与底栏对不齐的实现。
 *
 * 差别只在两处，都是参数：**项不带图标**（模式是字，不是图），**容器透明**
 * （顶栏就贴在页面底色上，再垫一层容器等于在页面里画了第二个页面）。
 *
 * ## 为什么不是底栏那种"图标 + 小字"
 *
 * 模式切换是随时要读的状态，不是要去的目的地。三个词居中、字号与正文同级，
 * 一眼能读出"现在是哪一档"；加上图标反而要在三个抽象图形里认出"规则"。
 *
 * @param mode 当前模式
 * @param onModeChange 点了另一档。组件不自己存状态 —— 模式属于隧道的运行时，
 *   真正的切换要过内核，界面只上报意愿
 */
@Composable
fun ProxyTopBar(
    mode: TunnelMode,
    onModeChange: (TunnelMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 顺序即枚举顺序：加一档模式 = `TunnelMode` 里加一行，这里不用动。
    val items = remember { TunnelMode.entries.map { TabBarItem(label = it.label) } }

    TabBar(
        items = items,
        selectedIndex = mode.ordinal,
        onSelect = { index -> onModeChange(TunnelMode.entries[index]) },
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding, vertical = Space.xs),
        height = ProxyTopBarDefaults.Height,
        containerColor = Color.Transparent,
    )
}

/** [ProxyTopBar] 的默认规格。 */
object ProxyTopBarDefaults {
    /** 栏高：比底栏矮一档 —— 它是「切模式」的控件，不是导航。 */
    val Height: Dp = 44.dp
}
