package com.liomix.virgo.feature.detect

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt

/**
 * 把 ippure 的 IP 卡片「搬」进来：一个只显示 `.iptable-container` 的 WebView。
 *
 * ## 为什么要注入
 *
 * 我们要的是那张表，不是那个网站：导航、搜索框、地图、广告、指纹脚本全都不该出现在页面上。
 * 页面加载完后注入一段 CSS，把 `body *` 全部藏起来、只放行这张表，并让它绝对定位贴到视口左上角。
 *
 * 同时**剥掉它自己的卡片外衣**（白底、圆角、投影、上下留白）—— 外衣由我们外面的 `Card` 提供。
 * 这就是「接管容器 UI」：容器是我们画的，里面那坨内容才是它的。
 *
 * ## 高度为什么由页面回报
 *
 * 表的高度既不是常量，也不是加载完就定：位置/系数是异步填进来的，会越长越高。
 * 让它内部滚动会和外层页面的滚动打架（同一屏两套滚动，手指落在哪儿结果不一样），
 * 所以这里让 JS 用 `ResizeObserver` 把容器真实高度报回来，Compose 照着设 WebView 高度 ——
 * 一页只有一条滚动轴。
 *
 * ## 链接
 *
 * 表里的 IP 是链接。卡片里的链接跳出去，等于把一个网页塞进「一张卡片」的位置，
 * 所以首次加载之后的所有导航都被吃掉，卡片保持静止。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun IpTableWebView(
    holder: WebViewHolder,
    modifier: Modifier = Modifier,
) {
    var contentHeightPx by remember { mutableStateOf(0) }

    // 量到真实高度之前先占一块地方：高度为 0 时 WebView 宽度也是 0，容器量不出东西，
    // 会永远停在「还没量到」。
    val measuredHeight = with(LocalDensity.current) { contentHeightPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (measuredHeight > 0.dp) measuredHeight else PlaceholderHeight),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { context ->
                CardWebView(context).apply {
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
                        // 后者会让整张表变成一张缩略图，字号也跟着糊。
                        loadWithOverviewMode = false
                        useWideViewPort = false
                        // 卡片要「刚好一屏宽」，缩放会让它和外面的排版对不上。
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                    }

                    // 桥只回传一个高度，且挂在我们自己的页面上；不暴露任何其它能力。
                    val host = this
                    addJavascriptInterface(
                        HeightBridge { px -> host.post { contentHeightPx = px } },
                        BridgeName,
                    )

                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String) {
                            view.evaluateJavascript(InjectScript, null)
                        }

                        // 首次加载之外的一切导航都在卡片里「无处可去」，直接吃掉。
                        override fun shouldOverrideUrlLoading(
                            view: WebView,
                            request: android.webkit.WebResourceRequest,
                        ): Boolean = true
                    }

                    loadUrl(PageUrl)
                    holder.webView = this
                }
            },
            onRelease = { view ->
                if (holder.webView === view) holder.webView = null
                view.destroy()
            },
        )

        if (measuredHeight == 0.dp) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                strokeWidth = 2.dp,
            )
        }
    }
}

/**
 * 只为一件小事存在的 WebView 子类：**别让外层跟着它滚**。
 *
 * 页面加载完、或页面里某个元素拿到焦点时，WebView 会向上层请求「把我这块滚进可视区」。
 * 外层是 LazyColumn，一响应就把卡片标题顶出屏幕 —— 打开这一页看到的是表的中间。
 * 这里把那个请求直接吃掉，滚动只由手指发起。
 */
private class CardWebView(context: android.content.Context) : WebView(context) {
    override fun requestRectangleOnScreen(rect: android.graphics.Rect?, immediate: Boolean): Boolean = false
}

/**
 * 刷新按钮要够得着 WebView。
 *
 * 用普通对象而不是 Compose 状态：写的是「视图引用」，不是「界面的值」，
 * 进状态只会在组合期多一次非法写入的告警。
 */
internal class WebViewHolder {
    var webView: WebView? = null
}

/** JS 回调：容器有多高。只在主线程写 Compose 状态，所以桥里先 `post` 一次。 */
private class HeightBridge(private val onHeight: (Int) -> Unit) {
    @JavascriptInterface
    fun height(px: Int) {
        onHeight(px)
    }
}

private const val PageUrl = "https://ippure.com/"
private const val BridgeName = "Virgo"
private val PlaceholderHeight = 280.dp

/**
 * 注入脚本：藏掉整站、只留那张表、剥掉它自己的卡片外衣、把高度报回来。
 *
 * 定时重跑几轮而不是只跑一次：表里的数据是异步填的，Vue 也可能把节点整个换掉；
 * 高度靠 `ResizeObserver` 跟着变，节点被换掉时重新挂一次观察。
 */
private val InjectScript = """
(function () {
  var STYLE_ID = 'virgo-card';
  var CSS = [
    'html, body { background: transparent !important; margin: 0 !important; padding: 0 !important; overflow: hidden !important; }',
    'body * { visibility: hidden !important; }',
    '.iptable-container, .iptable-container * { visibility: visible !important; }',
    // 地图：Leaflet 会拉瓦片、画一大块，和上面那几行经纬度说的是同一件事。
    // 坐标那行（.latlng）跟地图并排，要一起藏 —— 只藏地图会剩一个孤零零的「23.12, 113.25」。
    '.latlng, [class*="leaflet"] { display: none !important; }',
    '.iptable-container {',
    '  position: absolute !important;',
    '  left: 0 !important; top: 0 !important;',
    '  width: 100% !important;',
    '  margin: 0 !important;',
    '  padding-top: 0 !important; padding-bottom: 0 !important;',
    '  background: transparent !important;',
    '  box-shadow: none !important;',
    '  border-radius: 0 !important;',
    '}'
  ].join('\n');

  function ensureStyle() {
    if (document.getElementById(STYLE_ID)) return;
    var style = document.createElement('style');
    style.id = STYLE_ID;
    style.textContent = CSS;
    (document.head || document.documentElement).appendChild(style);
  }

  function card() { return document.querySelector('.iptable-container'); }

  var watched = null;
  function report() {
    var el = card();
    if (!el) return;
    // 页面里的尺寸是 CSS 像素，WebView 的高度参数要物理像素：差一个 devicePixelRatio。
    // 少乘这一下，表会比容器矮一截（或高出一截），底下就留一条空白。
    var px = el.getBoundingClientRect().height * (window.devicePixelRatio || 1);
    $BridgeName.height(Math.round(px));
    if (window.ResizeObserver && watched !== el) {
      watched = el;
      new ResizeObserver(report).observe(el);
    }
  }

  // 卡片默认只显示前几段，剩下的在「扩展」里（按钮 title 为「显示扩展」）。
  // 点一次即可；展开后文案变成「隐藏扩展」，所以后面几轮不会再把它点回去 ——
  // 用户自己也能按这个按钮收起来。
  function expand() {
    var btn = document.querySelector('.expand-btn-container');
    if (btn && btn.title === '显示扩展') btn.click();
  }

  function tick() { ensureStyle(); expand(); report(); }

  // 立即一次，随后几轮兜住「异步填数据 / 节点被替换」。
  tick();
  [120, 400, 900, 1800, 3000].forEach(function (delay) { setTimeout(tick, delay); });
})();
"""
