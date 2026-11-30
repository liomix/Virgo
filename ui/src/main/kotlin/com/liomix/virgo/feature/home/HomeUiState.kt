package com.liomix.virgo.feature.home

import androidx.compose.runtime.Immutable
import com.liomix.virgo.data.model.TrafficSpeed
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
    /** 此刻的上下行速率；隧道没跑时是 [TrafficSpeed.Idle]。 */
    val speed: TrafficSpeed = TrafficSpeed.Idle,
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
 * [todayUsed] 是"今天用掉多少"：拿订阅的已用当累计器，配上 `DailyUsage` 记下的当日基线
 * 算出来 —— 所以它是**机场那边的统计**，随刷新订阅更新，不是内核的实时计数。
 *
 * [remaining] 是本期还剩多少（`total - used`）。`total == 0` 的订阅是不限量，
 * 那时 [remaining] 也是 0，界面据此说"不限量"。
 */
@Immutable
data class HomeUsage(
    val todayUsed: Long,
    val remaining: Long,
    /** 有没有配额。不限量的订阅不该显示"还剩 0"。 */
    val metered: Boolean = true,
)
