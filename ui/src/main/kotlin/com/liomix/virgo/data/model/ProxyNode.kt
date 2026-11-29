package com.liomix.virgo.data.model

import androidx.compose.runtime.Immutable

/**
 * 一个节点。
 *
 * [delay] 用 `null` 而不是 `0` 或 `-1` 表示「还没测过」：延迟是会变少的，
 * 但「没有数字」和「数字是 0」是两件事 —— 前者排序要排在最后，后者会排在最前。
 *
 * [selected] 是内核给的「这一组当前用的是谁」，不是用户刚点的那一下。界面只读不写，
 * 写要经过 `patchSelector`，否则界面显示的选中和实际流量走的不是同一条。
 */
@Immutable
data class ProxyNode(
    val name: String,
    /** 协议类型，内核给的是小写（`ss` / `vmess` / `trojan`…）。 */
    val type: String = "",
    /** 延迟（毫秒）；`null` = 还没测过。 */
    val delay: Int? = null,
    val selected: Boolean = false,
    /** 节点地址。只用于测速与内核下发，界面上不显示。 */
    val server: String = "",
    /** 节点端口。同上。 */
    val port: Int = 0,
    /**
     * 卡片第二行的小标签：协议、UDP、传输方式。
     *
     * 在解析配置时就算好，而不是让界面拿 `type` 再猜一遍：这些字来自配置里的 `type` /
     * `udp` / `xudp` / `network`，是**事实**，不该由渲染层重新推导。
     */
    val tags: List<String> = emptyList(),
)
