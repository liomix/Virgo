package com.liomix.virgo.feature.detect

import androidx.compose.runtime.Composable

/**
 * 检测页的入口。
 *
 * 这里只是一层壳：页面内容由一个 WebView 自己管，没有要接的 ViewModel，也没有要传的参数。
 * 保留它是因为顶级页面统一从这个名字进来 —— 哪天这一页长出需要跨页面共享的状态，
 * 加 ViewModel 的位置就在这儿。
 */
@Composable
fun DetectRoute() {
    DetectScreen()
}
