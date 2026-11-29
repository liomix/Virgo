package com.liomix.virgo.designsystem

import androidx.compose.ui.unit.dp

/**
 * 8dp 基准的间距阶梯。页面里不要出现裸的 13.dp / 18.dp。
 */
object Space {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

/**
 * 页面级尺寸常量：左右安全边距、顶栏高度、列表行高。
 */
object Dimens {
    val screenPadding = 16.dp
    val topBarHeight = 56.dp
    val rowMinHeight = 56.dp
    val iconSize = 20.dp
    val navBarHeight = 56.dp
}
