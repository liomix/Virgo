package com.liomix.virgo.feature.detect

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.liomix.virgo.feature.detect.scripts.BridgeName
import com.liomix.virgo.feature.detect.scripts.pageAdapter

/**
 * 把 ippure 的 IP 表「搬」进来：一个只显示 `.iptable-container` 的 WebView。
 *
 * ## 为什么是注入而不是接口
 *
 * 那张表里的东西（多源位置对照、人机流量比、Cloudflare 系数、WebRTC 泄露、浏览器指纹）
 * 分别来自它未公开的内部接口与浏览器 API，没有一条能靠一次 GET 拼出来。所以整块借它的渲染，
 * 我们只负责三件事：只显示那一块、跟着我们的主题走、把高度量准。
 *
 * 怎么「只显示那一块」见 `scripts/PageStyle.kt`，怎么持续适配见 `scripts/PageAdapter.kt`。
 *
 * ## 高度为什么由页面回报
 *
 * 表的高度不是常量：位置先到、指纹最后到、扩展区还能再展开一半。让它内部滚动会和外层页面
 * 打架（同一屏两套滚动，手指落在哪儿结果不一样），所以让页面把容器真实高度报回来，
 * Compose 照着设 WebView 高度 —— 一页只有一条滚动轴。
 *
 * ## 视图活得比组合久
 *
 * WebView 存在 [DetectCache] 里，离开这一页只摘下不销毁（见 `DetectCache`）。所以这里
 * 既没有 `remember` 的视图状态，也没有绑在某一帧上的回调 —— 重挂时拿到的是同一个实例，
 * 高度也已经在缓存里，不会先闪一块占位。
 *
 * @param dark 当前是否深色主题；变了就重新注入，让那张表跟着换配色
 */
@Composable
internal fun IpTableWebView(
    dark: Boolean,
    modifier: Modifier = Modifier,
) {
    val script = remember(dark) { pageAdapter(dark = dark) }
    val height = with(LocalDensity.current) { DetectCache.heightPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (height > 0.dp) height else PlaceholderHeight),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context -> DetectCache.webView ?: createTableWebView(context) },
            update = { view ->
                DetectCache.script = script
                // 主题变了要重新跑一遍（深色类得跟着换）；同一份脚本不重复执行。
                if (DetectCache.applied != script) {
                    DetectCache.applied = script
                    view.evaluateJavascript(script, null)
                }
            },
            // 没有 onRelease：这里**不**碰视图的父子关系、也不销毁它。
            // 摘和挂都是 Compose 的活；手动 `removeView` 过，结果是切走再切回时视图没进树，
            // 页面一片空白（无障碍树里连 WebView 节点都没有，而日志里一条新请求也没有）。
        )

        if (height == 0.dp) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                strokeWidth = 2.dp,
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createTableWebView(context: Context): WebView = CardWebView(context).apply {
    setBackgroundColor(AndroidColor.TRANSPARENT)
    overScrollMode = View.OVER_SCROLL_NEVER
    // 这张表只是「内容」，不是可聚焦的控件：拿到焦点的 WebView 会让外层
    // 把它整个滚进可视区，标题就这样被顶出屏幕（实测过）。
    isFocusable = false
    isFocusableInTouchMode = false
    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
    isVerticalScrollBarEnabled = false
    isHorizontalScrollBarEnabled = false

    settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        // 按「设备宽度的 CSS 像素」渲染，而不是桌面视口缩小：
        // 后者会让整张表变成缩略图，字号也跟着糊。
        loadWithOverviewMode = false
        useWideViewPort = false
        setSupportZoom(false)
        builtInZoomControls = false
        displayZoomControls = false
    }

    // 桥只回传一个高度；不暴露任何其它能力。写的是缓存里的高度而不是某一帧的状态 ——
    // 这个视图可能比当前这帧组合活得久。
    val host = this
    addJavascriptInterface(
        HeightBridge { px -> host.post { DetectCache.heightPx = px } },
        BridgeName,
    )

    webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            // 页面换了一次，适配脚本得重新装一遍（样式与观察者都在页面里）。
            view.evaluateJavascript(DetectCache.script, null)
            // 下拉刷新的「刷完了」以这里为准：页面换完了，剩下的填充是它自己的事。
            DetectCache.markLoaded()
        }

        // 首次加载之后的一切导航都吃掉：卡片里的链接不该把这一页变成浏览器。
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
    }

    DetectCache.webView = this
    loadUrl(PageUrl)
}

/**
 * 只为一件小事存在的 WebView 子类：**别让外层跟着它滚**。
 *
 * 页面加载完、或页面里某个元素拿到焦点时，WebView 会向上层请求「把我这块滚进可视区」。
 * 外层是 LazyColumn，一响应就把页面标题顶出屏幕 —— 打开这一页看到的是表的中间。
 * 这里把那个请求直接吃掉，滚动只由手指发起。
 */
private class CardWebView(context: Context) : WebView(context) {

    override fun requestRectangleOnScreen(rect: android.graphics.Rect?, immediate: Boolean): Boolean = false

    /**
     * 不接触摸：这张表是「内容」，不是「应用」。
     *
     * 手势要归页面 —— 上下滚动、下拉刷新都得由外层的 LazyColumn 统一处理，一页只留一条
     * 滚动轴。表里的链接本来就拦了、扩展区本来就自动展开了，所以不接管触摸并不损失功能。
     */
    override fun onTouchEvent(event: MotionEvent): Boolean = false
}

/** JS 回调：容器有多高。桥在后台线程调回来，所以先 `post` 到主线程再写 Compose 状态。 */
private class HeightBridge(private val onHeight: (Int) -> Unit) {
    @JavascriptInterface
    fun height(px: Int) {
        onHeight(px)
    }
}

private const val PageUrl = "https://ippure.com/"
private val PlaceholderHeight = 240.dp
