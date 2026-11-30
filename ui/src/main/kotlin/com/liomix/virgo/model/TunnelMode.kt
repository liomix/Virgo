package com.liomix.virgo.model

/**
 * 代理模式。属于 UI 侧的展示模型，接服务层后再映射到 core 的 TunnelState.Mode。
 */
enum class TunnelMode(val label: String, val description: String, val clashValue: String) {
    Rule("规则", "按规则分流，未命中的走直连", "rule"),
    Global("全局", "所有流量走代理", "global"),
    Direct("直连", "全部不走代理", "direct"),
}
