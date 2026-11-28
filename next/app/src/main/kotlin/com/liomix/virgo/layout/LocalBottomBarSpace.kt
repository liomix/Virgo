package com.liomix.virgo.layout

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 底栏占位高度。由 NavHost 下发，页面据此给内容留出底部空间。
 *
 * 页面不需要知道"那是一条导航栏"，只需要知道"底下被占了多少"。
 */
val LocalBottomBarSpace = staticCompositionLocalOf<Dp> { 0.dp }
