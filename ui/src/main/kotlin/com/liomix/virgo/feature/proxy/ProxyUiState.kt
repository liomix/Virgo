package com.liomix.virgo.feature.proxy

import androidx.compose.runtime.Immutable
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.model.TunnelMode

/**
 * 代理页状态：模式、排序、以及「此刻这一片节点区」。
 *
 * ## 为什么节点只有一片
 *
 * 页面上同时只看得见一个订阅的节点。把"所有订阅的节点"摊平成 `Map<订阅, 节点>` 再让界面
 * 挑一片，等于让界面持有"哪一片"这件事 —— 换订阅时就得先清空、再填、再判断清空和填的
 * 先后，中间那几帧必然是错的。
 *
 * 收成一片之后，换订阅在状态里只表现为 [section] 换了一整个对象：界面拿到的永远
 * "要么是完整的 A，要么是完整的 B"，没有中间态。
 */
@Immutable
data class ProxyUiState(
    val mode: TunnelMode = TunnelMode.Rule,
    val sort: ProxySort = ProxySort.Default,
    /** 当前订阅的节点区；`null` = 一条订阅都没有。 */
    val section: ProxySection? = null,
)

/**
 * 一片节点区：属于哪个订阅 + 它的节点。
 *
 * [nodes] 已经在状态层排好序（见 [com.liomix.virgo.model.sortedFor]），界面只负责画。
 * 排序放在这里而不是界面里，是因为"排好的顺序"也是这一片数据的一部分：
 * 同一次订阅、换一种排序，用户看到的就是另一片列表，界面不该各自再排一次。
 */
@Immutable
data class ProxySection(
    val subscription: Subscription,
    val nodes: List<ProxyNode>,
)
