package com.liomix.virgo.feature.detect

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.liomix.virgo.data.repository.SubscriptionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map

/**
 * 检测页的入口：页面内容由 WebView 自己管，这里只多接一条"节点换了要重查"的线。
 *
 * ## 为什么要在这里监听
 *
 * 节点切换发生在代理页，但**受影响的**是这一页：出口 IP 变了，这上面的每一样（归属地、
 * 风控系数、指纹）都不是当前节点的了。让代理页去调 `DetectCache` 等于把"检测页是什么"
 * 的知识塞进代理页；反过来，让检测页盯着"当前选中的节点"这个事实，谁改的、怎么改的都无所谓。
 *
 * ## 为什么不是一变就查
 *
 * 用户会连点：挑节点时三四下点过去是常态。每一下都重查，等于给中间那几张作废的节点
 * 各拉一次网页。所以这里是"停下来之后再查"：`collectLatest` 会在新一次变化到来时取消
 * 上一次还没发出的重查，整串点击只留下最后一次。
 */
@Composable
fun DetectRoute() {
    val context = LocalContext.current.applicationContext
    val subscriptions = remember(context) { SubscriptionRepository.instance(context) }

    LaunchedEffect(subscriptions) {
        subscriptions.items
            .map { items ->
                // 只认"哪条订阅、选中了哪个节点"：用量刷新也会让 items 发新值，
                // 那不是切换，不该把检测结果作废。
                items.firstOrNull()?.let { it.id to it.selectedNode }
            }
            .distinctUntilChanged()
            // 第一次发的是"进来时就已经是这样"，那不算切换。
            .drop(1)
            .collectLatest {
                delay(NodeSwitchQuietMs)
                DetectCache.invalidate()
            }
    }

    DetectScreen()
}

/** 连点之后的静默窗口：最后一次点击后这么久没有新动作，才真的重查。 */
private const val NodeSwitchQuietMs = 600L
