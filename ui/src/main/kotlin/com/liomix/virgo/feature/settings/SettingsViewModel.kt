package com.liomix.virgo.feature.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.data.store.UiPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * 设置页状态持有者。
 *
 * 显示类偏好（节点前缀过滤）直接读写 [UiPreferences] —— 它自己就会落盘、自己就是
 * 一份 `StateFlow`，这里不需要再存一遍；重复一份只会多出"页面上的开关和实际生效的值不一致"
 * 这种可能。
 *
 * 开机自启 / 自动更新还在等内核：它们要写的偏好在 :background 进程里，改法不是本地存一个
 * boolean 就算数，所以先只改界面，注释里留着 TODO。
 */
class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = UiPreferences.instance(application)

    private val local = MutableStateFlow(SettingsUiState())

    val uiState: StateFlow<SettingsUiState> =
        combine(local, preferences.stripNodePrefix) { state, stripPrefix ->
            state.copy(stripNodePrefix = stripPrefix)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(StopTimeoutMs),
            initialValue = SettingsUiState(stripNodePrefix = preferences.stripNodePrefix.value),
        )

    fun toggleLaunchOnBoot() {
        local.update { it.copy(launchOnBoot = !it.launchOnBoot) }
        // TODO(service): 写入偏好在 :background 进程，并注册开机广播
    }

    fun toggleAutoUpdate() {
        local.update { it.copy(autoUpdateSubscription = !it.autoUpdateSubscription) }
        // TODO(service): 写入偏好并调度更新任务
    }

    /** 节点前缀过滤：立即生效、立即落盘 —— 代理页读的是同一份 flow。 */
    fun toggleStripNodePrefix() {
        preferences.setStripNodePrefix(!preferences.stripNodePrefix.value)
    }

    private companion object {
        const val StopTimeoutMs = 5_000L
    }
}
