package com.liomix.virgo.feature.proxy

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ProxyViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ProxyUiState())
    val uiState: StateFlow<ProxyUiState> = _uiState.asStateFlow()

    /** 导入配置：接服务层后在这里调内核的配置解析，成功与否都落回 uiState。 */
    fun importConfig() {
        // TODO(service): 读取订阅/本地配置并解析 proxy-groups
    }

    /** 刷新策略组列表。 */
    fun refresh() {
        // TODO(service): 从内核拉取当前策略组
    }
}
