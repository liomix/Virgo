package com.liomix.virgo.feature.home

import androidx.compose.runtime.Immutable

/**
 * 首页的状态形状。
 *
 * 只有"通没通"与"正在通"两项。接上服务层之后这里会长出上行/下行速率、已转发总量、
 * 当前节点等字段，但它们都不改变这一页回答的问题。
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
)
