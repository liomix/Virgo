package com.liomix.virgo.component

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * 浮层窗口的统一调校：两种弹层都跑这一遍。
 *
 * ## 三件事
 *
 * 1. **关掉系统的 dim**。Compose 的 Dialog 自带一层变暗，它在窗口出现的那一刻就满格、
 *    没有渐入；我们自己在内容里画的遮罩还要从 0 淡到 0.32，两层叠加，打开的头几帧
 *    就是一块不透光的黑闪过去。
 * 2. **窗口底色透明**。否则系统给的那层 decor 底会从圆角外面漏出来。
 * 3. **键盘不让窗口自己缩放**（`ADJUST_NOTHING`）。默认的 `adjustResize` 会在键盘弹出的
 *    每一帧里改一次窗口高度，连带整块面板、背后的页面一起重新测量 —— 看起来就是
 *    「一唤键盘就卡」。改成不缩放之后，IME 的 inset 照常上报，由面板自己的 `imePadding`
 *    顶上去：一次布局，只动这一层。
 *
 * Dialog 的窗口对象只能从内容自己的父 View 拿：`LocalView` 在 Dialog 里就是那个挂载点，
 * 它的 parent 实现了 [DialogWindowProvider]。拿不到就什么都不做 —— 调优失败不该让弹层开不出来。
 */
@Composable
internal fun PopWindowChrome() {
    val view = LocalView.current
    LaunchedEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        window.setDimAmount(0f)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
    }
}
