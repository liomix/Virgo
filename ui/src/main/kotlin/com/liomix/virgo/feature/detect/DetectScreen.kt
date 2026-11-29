package com.liomix.virgo.feature.detect

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.liomix.virgo.component.PullRefresh
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.isDark
import com.liomix.virgo.layout.BaseScreenList

/**
 * 检测页：ippure 的那张 IP 信息表，直接铺在页面上。
 *
 * 没有标题、没有刷新按钮 —— 这一页只有内容，刷新靠下拉。
 * 表自己就有分组带子（位置、系数、指纹各一组），再裹一张卡是框套框；展开后有三屏高，
 * 三屏高的圆角不表达「一块东西」，只表达「一个网页」。
 *
 * 这一页没有 ViewModel：没有要跨页面共享的状态，也没有要落盘的东西。
 * 「是否在刷新」是手势侧的临时状态，`remember` 就够；真正的加载进度在 WebView 里。
 */
@Composable
fun DetectScreen(modifier: Modifier = Modifier) {
    val holder = remember { WebViewHolder() }
    val dark = LocalAppearance.current.appearance.mode.isDark()
    var refreshing by remember { mutableStateOf(false) }

    PullRefresh(
        isRefreshing = refreshing,
        onRefresh = {
            // WebView 还没建好就没有「刷新」可言，别把指示器留在转圈状态。
            holder.webView?.let { view ->
                refreshing = true
                view.reload()
            }
        },
        modifier = modifier.fillMaxSize(),
    ) {
        BaseScreenList(modifier = Modifier.fillMaxSize()) {
            item {
                IpTableWebView(
                    holder = holder,
                    dark = dark,
                    onPageLoaded = { refreshing = false },
                )
            }
        }
    }
}
