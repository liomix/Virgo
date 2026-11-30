package com.liomix.virgo.service

import android.content.Context
import com.liomix.virgo.common.log.Log
import com.liomix.virgo.core.Clash
import com.liomix.virgo.core.model.*
import com.liomix.virgo.service.data.Selection
import com.liomix.virgo.service.data.SelectionDao
import com.liomix.virgo.service.remote.IClashManager
import com.liomix.virgo.service.remote.ILogObserver
import com.liomix.virgo.service.store.ServiceStore
import com.liomix.virgo.service.util.sendOverrideChanged
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.ReceiveChannel

class ClashManager(private val context: Context) : IClashManager,
    CoroutineScope by CoroutineScope(Dispatchers.IO) {
    private val store = ServiceStore(context)
    private var logReceiver: ReceiveChannel<LogMessage>? = null

    override fun queryTunnelState(): TunnelState {
        return Clash.queryTunnelState()
    }

    override fun queryTrafficTotal(): Long {
        return Clash.queryTrafficTotal()
    }

    override fun queryProxyGroupNames(excludeNotSelectable: Boolean): List<String> {
        return Clash.queryGroupNames(excludeNotSelectable)
    }

    override fun queryProxyGroup(name: String, proxySort: ProxySort): ProxyGroup {
        return Clash.queryGroup(name, proxySort)
    }

    override fun queryConfiguration(): UiConfiguration {
        return Clash.queryConfiguration()
    }

    override fun queryProviders(): ProviderList {
        return ProviderList(Clash.queryProviders())
    }

    override fun queryOverride(slot: Clash.OverrideSlot): ConfigurationOverride {
        return Clash.queryOverride(slot)
    }

    override fun patchSelector(group: String, name: String): Boolean {
        return Clash.patchSelector(group, name).also {
            val current = store.activeProfile ?: return@also

            if (it) {
                SelectionDao().setSelected(Selection(current, group, name))
            } else {
                SelectionDao().removeSelected(current, group)
            }
        }
    }

    override fun selectNode(name: String): Boolean {
        val groups = runCatching { Clash.queryGroupNames(true) }.getOrDefault(emptyList())
        var applied = false
        for (group in groups) {
            val detail = runCatching { Clash.queryGroup(group, ProxySort.Default) }.getOrNull() ?: continue
            if (detail.proxies.none { it.name == name }) continue
            // patchSelector 顺手把这次选择写进 Selection 表 —— 下次载配置会自动应用。
            applied = patchSelector(group, name) || applied
        }
        return applied
    }

    override fun setMode(mode: String): Boolean {
        val target = when (mode) {
            "rule" -> TunnelState.Mode.Rule
            "global" -> TunnelState.Mode.Global
            "direct" -> TunnelState.Mode.Direct
            else -> return false
        }

        // 只改这一个字段，别的 override（端口、DNS…）原样带回去，别一次切换把用户其它设置清掉。
        val current = Clash.queryOverride(Clash.OverrideSlot.Session)
        patchOverride(Clash.OverrideSlot.Session, current.copy(mode = target))
        return true
    }

    override fun patchOverride(slot: Clash.OverrideSlot, configuration: ConfigurationOverride) {
        Clash.patchOverride(slot, configuration)

        context.sendOverrideChanged()
    }

    override fun clearOverride(slot: Clash.OverrideSlot) {
        Clash.clearOverride(slot)
    }

    override suspend fun healthCheck(group: String) {
        return Clash.healthCheck(group).await()
    }

    override suspend fun updateProvider(type: Provider.Type, name: String) {
        return Clash.updateProvider(type, name).await()
    }

    override fun setLogObserver(observer: ILogObserver?) {
        synchronized(this) {
            logReceiver?.apply {
                cancel()

                Clash.forceGc()
            }

            if (observer != null) {
                logReceiver = Clash.subscribeLogcat().also { c ->
                    launch {
                        try {
                            while (isActive) {
                                observer.newItem(c.receive())
                            }
                        } catch (e: CancellationException) {
                            // intended behavior
                            // ignore
                        } catch (e: Exception) {
                            Log.w("UI crashed", e)
                        } finally {
                            withContext(NonCancellable) {
                                c.cancel()

                                Clash.forceGc()
                            }
                        }
                    }
                }
            }
        }
    }
}