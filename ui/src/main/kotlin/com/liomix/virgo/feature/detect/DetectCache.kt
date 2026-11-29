package com.liomix.virgo.feature.detect

import android.os.SystemClock
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 检测页的缓存。
 *
 * ## 缓存什么
 *
 * 这一页的全部内容就是一个 WebView：数据是页面自己请求的（十几个内部接口 + 浏览器 API），
 * 没有一份能单独存下来的「结果」。所以缓存只能是**别让它死** —— 离开这一页只是把视图
 * 从窗口上摘下，回来再挂回去，页面里那份数据还在，也就不会重新发一轮请求。
 *
 * 顺带把高度也留在这儿：摘下来之后页面不会再报高度，不留着它，回来时会先闪一下占位块。
 *
 * ## 什么时候作废
 *
 * 1. 手动下拉刷新 → [reload]
 * 2. 节点切换 → [invalidate]（节点功能还没有，所以现在没有调用点）
 * 3. 停留超过 [TtlMs] → 由 [remainingMs] 告诉界面还剩多久
 *
 * ## 为什么是一个 object
 *
 * 它的寿命必须比页面长：页面在 Pager 里滚出屏幕就会被回收，而缓存恰恰要在那之后还活着。
 * 又因为它只属于这个模块，就没有注册进任何全局容器，也没有落盘 —— 进程被杀之后它自然没了，
 * 而那种时候数据也确实该重新查一次。
 */
internal object DetectCache {

    /** 一份数据能停留多久：IP 归属这类信息变得慢，一刻钟既不像旧数据，也不必频繁重查。 */
    private const val TtlMs = 15 * 60 * 1000L

    /** 活着的那个 WebView；离开页面时只摘下，不销毁。 */
    var webView: WebView? = null

    /** 当前主题下的适配脚本（随深浅色变化）。 */
    var script: String = ""

    /** 已经注入过的那一份；同一份不重复执行。 */
    var applied: String = ""

    /** 页面最近一次量到的高度（物理像素）。回来时先按它占位，不用等重新量。 */
    var heightPx by mutableIntStateOf(0)

    /** 上次加载完成的时刻；`0` 表示还没有缓存。界面也读它来决定「还有多久该重查」。 */
    var loadedAt by mutableLongStateOf(0L)
        private set

    /** 正在重新加载。下拉指示器只认它 —— 它得比某一帧组合活得久，所以放在这里。 */
    var reloading by mutableStateOf(false)
        private set

    /** 距离该重查还有多久；`0` 表示现在就该查（没有缓存，或已经过期）。 */
    fun remainingMs(now: Long = SystemClock.elapsedRealtime()): Long =
        if (loadedAt == 0L) 0L else (TtlMs - (now - loadedAt)).coerceAtLeast(0L)

    /** 页面加载完成。 */
    fun markLoaded(now: Long = SystemClock.elapsedRealtime()) {
        loadedAt = now
        reloading = false
    }

    /** 重新加载当前页面。视图还没建好时什么也不做 —— 它稍后会自己加载。 */
    fun reload() {
        val view = webView ?: return
        reloading = true
        view.reload()
    }

    /**
     * 作废这份缓存，并立刻重查。
     *
     * 节点切换要的就是这个 —— 出口 IP 变了，页面上的每一样都不是当前节点的了。
     * 节点列表还没做，所以现在没有调用点；做的时候在切换成功的回调里调它。
     */
    fun invalidate() {
        loadedAt = 0L
        reload()
    }
}
