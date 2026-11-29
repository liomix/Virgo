package com.liomix.virgo.feature.detect

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import com.liomix.virgo.component.Loading
import com.liomix.virgo.component.PullRefresh
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.isDark
import com.liomix.virgo.layout.BaseScreenList
import kotlinx.coroutines.delay

/**
 * 检测页：ippure 的那张 IP 信息表，直接铺在页面上。
 *
 * 没有标题、没有刷新按钮 —— 这一页只有内容，刷新靠下拉。
 * 表自己就有分组带子（位置、系数、指纹各一组），再裹一张卡是框套框；展开后有三屏高，
 * 三屏高的圆角不表达「一块东西」，只表达「一个网页」。
 *
 * 这一页也没有 ViewModel：没有要跨页面共享的状态，也没有要落盘的东西。它有的是**缓存** ——
 * 而缓存的对象是一个 WebView，不是一份数据，所以它落在 [DetectCache] 里（那个对象必须比
 * 这一页的组存活得久，`remember` 做不到）。
 */
@Composable
fun DetectScreen(modifier: Modifier = Modifier) {
    val dark = LocalAppearance.current.appearance.mode.isDark()

    // 一个 effect 覆盖三种时机，不需要另设定时器：
    //   · 缓存还新 → 只等到它过期那一刻（页面一直开着也不会停在旧数据上）；
    //   · 回来时已过期 → 立刻重查；
    //   · 手动刷新 / 节点切换改了时点 → 这里跟着重排，重新计一刻钟。
    //
    // 没有缓存（`loadedAt == 0`）就直接返回：那是首次进入，视图正在自己加载，
    // 这里再叫一次就成了加载两遍。而 [DetectCache.invalidate] 在清零的同一刻已经把
    // 重查发出去了，所以「作废」不会被这条提前返回挡掉。
    LaunchedEffect(DetectCache.loadedAt) {
        if (DetectCache.loadedAt == 0L) return@LaunchedEffect
        DetectCache.remainingMs().takeIf { it > 0 }?.let { delay(it) }
        DetectCache.reload()
    }

    // 刷新是组件：这一页要真的去拉数据，所以自己套一层。拉扯感由骨架提供，不归这里管。
    PullRefresh(
        isRefreshing = DetectCache.reloading,
        onRefresh = DetectCache::reload,
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            BaseScreenList(modifier = Modifier.fillMaxSize()) {
                item {
                    IpTableWebView(dark = dark)
                }
            }

            // 还没拿到内容：盖一层加载。底下那块 240dp 占位是留给 WebView 量尺寸用的，
            // 不该让人看见；页面把真实高度报回来之后这一层自己撤掉（不需要额外的状态）。
            // 底色是必须的：加载失败时 WebView 会画它自己的错误页（「网页无法打开」），
            // 那几行字从加载层背后透出来，比空着还乱。
            if (DetectCache.heightPx == 0) {
                Loading(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    onRetry = DetectCache::reload,
                )
            }
        }
    }
}
