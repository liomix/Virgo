package com.liomix.virgo.service.remote

import com.liomix.virgo.core.Clash
import com.liomix.virgo.core.model.*
import com.github.kr328.kaidl.BinderInterface

@BinderInterface
interface IClashManager {
    fun queryTunnelState(): TunnelState
    fun queryTrafficTotal(): Long
    fun queryProxyGroupNames(excludeNotSelectable: Boolean): List<String>
    fun queryProxyGroup(name: String, proxySort: ProxySort): ProxyGroup
    fun queryConfiguration(): UiConfiguration
    fun queryProviders(): ProviderList

    fun patchSelector(group: String, name: String): Boolean

    /**
     * 让所有包含 [name] 的可选组都切到这个节点。
     *
     * 一个节点常常同时挂在「节点选择」和「全局」两个组下；只改一个，切到全局模式就又走回旧节点。
     *
     * @return 至少有一个组接受了
     */
    fun selectNode(name: String): Boolean

    /**
     * 切换分流模式（`rule` / `global` / `direct`）。
     *
     * 模式不是 selector，没有"即时 patch"的通道：它是配置的一部分，所以写进 Session override，
     * 再让 [ConfigurationModule] 重载一次配置 —— 那条链路已经在了（override 变更广播）。
     *
     * @return 参数认识、并且已经发出去了
     */
    fun setMode(mode: String): Boolean

    suspend fun healthCheck(group: String)
    suspend fun updateProvider(type: Provider.Type, name: String)

    fun queryOverride(slot: Clash.OverrideSlot): ConfigurationOverride
    fun patchOverride(slot: Clash.OverrideSlot, configuration: ConfigurationOverride)
    fun clearOverride(slot: Clash.OverrideSlot)

    fun setLogObserver(observer: ILogObserver?)
}