package com.liomix.virgo.feature.home

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 首页状态持有者。
 *
 * 现在是自持的本地状态；接服务层后构造函数会注入内核桥（启停、流量统计），
 * 届时把 [toggleRunning] 换成一次真实的启停调用即可，UI 侧一行不用改。
 */
class HomeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    fun toggleRunning() {
        _uiState.update { it.copy(running = !it.running) }
    }
}
