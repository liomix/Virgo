package com.liomix.virgo.feature.proxy

import androidx.compose.runtime.Immutable
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.repository.TestProgress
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
    /** 节点名只显示中文及其之后的部分（设置里的开关，见 `UiPreferences`）。 */
    val stripNodePrefix: Boolean = false,
)

/**
 * 一片节点区：属于哪个订阅 + 它的节点，以及这一片此刻的加载状态。
 *
 * [nodes] 已经在状态层排好序（见 [com.liomix.virgo.model.sortedFor]），选中标记也已经
 * 按订阅上的 [Subscription.selectedNode] 对上号，界面只负责画。
 *
 * 加载状态放在这一片里而不是页面级：切订阅时"另一片"的处境不一样 —— 有节点的照常显示、
 * 只是顶上多一条细线；没节点的才整片换成转圈。页面级的一个 boolean 表达不了这件事。
 */
@Immutable
data class ProxySection(
    val subscription: Subscription,
    val nodes: List<ProxyNode>,
    /** 正在读配置。旧节点仍在 [nodes] 里时，界面只加一条进度线，不清屏。 */
    val loading: Boolean = false,
    /** 上一次读取失败的原因；`null` = 没有失败。 */
    val error: String? = null,
    /** 正在测速的进度；`null` = 没在测。 */
    val testing: TestProgress? = null,
)
