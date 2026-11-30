package com.liomix.virgo.data.model

import androidx.compose.runtime.Immutable

/**
 * 此刻的上下行速率，单位是字节/秒。
 *
 * [TrafficSpeed.Idle] 是"隧道没跑"和"读不到"共用的一档：界面上这两种情况长一个样
 * （两条横线），没必要为它们各留一个字段。
 */
@Immutable
data class TrafficSpeed(
    val upload: Long = 0,
    val download: Long = 0,
) {
    /** 有没有在动。用来决定是显示数字还是显示短横线。 */
    val isMoving: Boolean get() = upload > 0 || download > 0

    companion object {
        val Idle = TrafficSpeed()
    }
}
