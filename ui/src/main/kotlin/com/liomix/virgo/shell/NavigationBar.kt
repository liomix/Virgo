package com.liomix.virgo.shell

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.GlassStyle
import com.liomix.virgo.component.LocalBackdropState
import com.liomix.virgo.component.TabBar
import com.liomix.virgo.component.TabBarDefaults
import com.liomix.virgo.component.TabBarItem
import com.liomix.virgo.component.backdropBlur
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space

/**
 * 底部导航栏：悬浮的真毛玻璃胶囊，五项等宽，正中那项是实心圆。
 *
 * ## 真毛玻璃怎么来的
 *
 * 不是给胶囊加 `Modifier.blur()`（那只糊自己），而是从 [LocalBackdropState] 取一份
 * 「整屏内容被录下来的图层」，把自己覆盖的那一块模糊后画进胶囊形状里 —— 与 CSS 的
 * `backdrop-filter` 同一个原理。所以：
 *
 * - **内容必须从胶囊下面穿过**（`BaseScreenLayout` 不再在底部扣高度），否则背后是纯色底，
 *   模糊了也看不出区别；
 * - 模糊层画完后，胶囊再叠一层半透明的 `surface` 填充与白色发丝边（见 [GlassStyle.frosted]）；
 *   那层填充有多实就是「导航栏透明度」，由 `LocalAppearance` 下发。
 *
 * Android 12 以下没有 `RenderEffect`，[backdropBlur] 会整体跳过，退化成普通半透明 ——
 * 而不是画一块没糊的复制品。
 *
 * 它只负责「长什么样、点了回调什么」，不碰路由。
 *
 * @param items 五项，顺序即从左到右；`emphasized = true` 的那项渲染成圆形
 * @param selectedIndex 当前选中下标
 * @param onSelect 点击回调，只回传下标
 * @param modifier 位置与内边距由调用方给（贴底、左右留白、系统手势区）
 */
@Composable
fun NavigationBar(
    items: List<TabBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backdrop = LocalBackdropState.current
    // 自己在根坐标系里的位置：模糊层是整屏录的，要靠这个位置把它对齐到自己身上。
    var positionInRoot by remember { mutableStateOf(Offset.Zero) }

    TabBar(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        glassStyle = GlassStyle.frosted(fillAlpha = LocalAppearance.current.appearance.barAlpha),
        modifier = modifier
            .onGloballyPositioned { positionInRoot = it.positionInRoot() }
            // 投影在外、模糊居中、填充在内：影子是「浮起来」，模糊是「透过去」，
            // 顺序反了会把影子也糊掉。
            .shadow(
                elevation = NavigationBarDefaults.ShadowElevation,
                shape = CircleShape,
                clip = false,
            )
            .backdropBlur(
                state = backdrop,
                shape = CircleShape,
                offset = { positionInRoot },
                blurRadius = NavigationBarDefaults.BlurRadius,
            ),
    )
}

/** [NavigationBar] 的默认规格。 */
object NavigationBarDefaults {
    /**
     * 底栏占位高度：栏高 + 上下留白。
     *
     * 由导航宿主下发给 `BaseScreenLayout`，页面据此让最后一项能滚到栏之上 ——
     * 页面不知道底下是导航栏，只知道「这一块被占了」。
     */
    val BottomBarReserve: Dp = TabBarDefaults.Height + Space.lg

    /** 悬浮投影高度：够看出浮起，又不至于在浅色底上糊成一圈灰。 */
    val ShadowElevation: Dp = 14.dp

    /** 模糊半径：接近 CSS 的 `blur(11px)`，在手机密度下约 16dp。 */
    val BlurRadius: Dp = 16.dp
}
