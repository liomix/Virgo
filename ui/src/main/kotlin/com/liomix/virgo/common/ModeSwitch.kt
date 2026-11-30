package com.liomix.virgo.common

import com.liomix.virgo.data.repository.TunnelRepository
import com.liomix.virgo.data.store.ProxyModeStore
import com.liomix.virgo.model.TunnelMode

/**
 * 切分流模式：改状态、推内核，然后给出一句要说的话。
 *
 * 两个地方都能切（首页那张卡的「模式」下拉、代理页的规则栏），所以动作与文案都只写在这里 ——
 * 各写一份的话，两处的成功文案迟早会不一样，而「界面说切了、内核没切」这种不一致最难查。
 *
 * ## 顺序为什么是"先推、后改状态"
 *
 * 隧道跑着的时候，界面上那个值只是内核那边的影子。先改本地再推，内核一旦不接，
 * 界面就会写着"全局"、流量还在走规则。所以跑着时先推，接住了才改状态；没跑时直接记下来 ——
 * 那时没有"内核那边"可言，下次启动会把当前模式一并带上去（见 `HomeViewModel.start`）。
 *
 * @return 提示文案。成功与失败都是完整的一句话，调用方直接交给 toast。
 */
internal suspend fun switchMode(next: TunnelMode, tunnel: TunnelRepository): String {
    if (tunnel.running.value && !tunnel.applyMode(next)) {
        return "内核没接住，还留在${ProxyModeStore.mode.value.label}模式"
    }
    ProxyModeStore.set(next)
    return "已切换到${next.label}模式"
}
