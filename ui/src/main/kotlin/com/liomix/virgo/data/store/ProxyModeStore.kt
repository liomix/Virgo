package com.liomix.virgo.data.store

import com.liomix.virgo.model.TunnelMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 代理模式（规则 / 全局 / 直连）。
 *
 * 代理页改它、首页读它，所以必须是**同一份**。两个页面各持一个 `MutableStateFlow` 的话，
 * 在代理页切成全局、回到首页还是"规则模式" —— 用户会以为没切成功。
 *
 * 接上内核之后这里也仍然成立：写入要改成"先请求、成功后由内核推回来的值覆盖"，
 * 而不是本地直接改（否则会出现界面上写着全局、实际还在走规则）。
 */
object ProxyModeStore {

    private val _mode = MutableStateFlow(TunnelMode.Rule)

    /** 当前模式。页面只读。 */
    val mode: StateFlow<TunnelMode> = _mode.asStateFlow()

    fun set(next: TunnelMode) {
        _mode.value = next
    }
}
