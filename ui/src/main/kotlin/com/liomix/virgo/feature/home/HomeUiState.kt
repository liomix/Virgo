package com.liomix.virgo.feature.home

import androidx.compose.runtime.Immutable
import com.liomix.virgo.model.TunnelMode

/**
 * 首页的状态形状。
 *
 * 这一页回答三个问题：**通没通**（[running] / [starting]）、**走的是谁**（[node]）、
 * **用掉多少**（[usage]）。模式单独拎出来，是因为它同时被首页与代理页读改，
 * 不属于"这一次启动"。
 */
@Immutable
data class HomeUiState(
    /** 隧道是否在运行。真相在后台进程，这里只是它推过来的那一份。 */
    val running: Boolean = false,
    /**
     * 正在启动：导配置、要授权、拉起服务，这三步都可能花上几秒。
     *
     * 与 [running] 分开而不是合成一个三态：启动失败要回到"没通"，而"正在通"不是一个
     * 终端状态 —— 分开之后，界面不必在失败时猜自己该退回哪一格。
     */
    val starting: Boolean = false,
    /** 当前节点；`null` = 还没有订阅。 */
    val node: HomeNodeInfo? = null,
    /** 当前订阅的用量；`null` = 还没拉到（或这个地址根本不返回用量）。 */
    val usage: HomeUsage? = null,
    /** 代理模式：与代理页同一份，见 `ProxyModeStore`。 */
    val mode: TunnelMode = TunnelMode.Rule,
)

/**
 * 当前节点。
 *
 * [delay] 是这一片节点测出来的那个数；`null` = 还没测过。速率不在这里 —— 它来自内核的
 * 实时统计，没接上之前界面显示一条短横线，而不是给个 0 假装在跑。
 */
@Immutable
data class HomeNodeInfo(
    val name: String,
    val delay: Int? = null,
)

/**
 * 用量。
 *
 * 这两个数来自订阅协议（`subscription-userinfo` 响应头）的"已用 / 总量"。
 * 不是"今日使用" —— 那个要按天累计内核的流量，现在还没有这个来源。
 */
@Immutable
data class HomeUsage(
    val used: Long,
    /** `0` = 不限量。 */
    val total: Long,
)
