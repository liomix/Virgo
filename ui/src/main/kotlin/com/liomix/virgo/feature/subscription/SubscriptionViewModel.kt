package com.liomix.virgo.feature.subscription

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.feature.subscription.data.Subscription
import com.liomix.virgo.feature.subscription.data.SubscriptionRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 订阅页的接线层：把界面上的动作翻成对服务层的调用。
 *
 * 它自己**不持有**列表 —— 列表在 [SubscriptionRepository] 里，那样才落得了盘、
 * 也才活得过页面的进出。这里只多一个「正在导入」的临时标记。
 *
 * 失败信息走 [messages] 这条一次性通道，而不是塞进 UiState：一句话说完就该消失，
 * 留在状态里会变成「每次重组都要再念一遍」的幽灵。典型的一条是二维码里不是订阅地址。
 */
class SubscriptionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SubscriptionRepository(application)
    private val importing = MutableStateFlow(false)

    val uiState: StateFlow<SubscriptionUiState> =
        combine(repository.items, importing) { items, busy ->
            SubscriptionUiState(items = items, importing = busy)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(StopTimeoutMs),
            initialValue = SubscriptionUiState(items = repository.items.value),
        )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun importUrl(url: String) = importing {
        repository.import(url, Subscription.Source.Url)
    }

    /**
     * 扫码的结果当成一条地址导入。
     *
     * 先看它像不像地址：二维码里可能是一段聊天记录、一张名片、一个 Wi-Fi 配置，
     * 全当订阅塞进列表就多了一张永远更新失败的卡，比什么都不做更糟。
     */
    fun importQr(text: String) = importing {
        if (text.startsWith("http://") || text.startsWith("https://")) {
            repository.import(text, Subscription.Source.Qr)
        } else {
            _messages.tryEmit("这个二维码里不是订阅地址")
            null
        }
    }

    fun importFile(uri: Uri) = importing {
        repository.importFile(uri)
    }

    fun move(from: Int, to: Int) {
        viewModelScope.launch { repository.move(from, to) }
    }

    fun remove(id: String) {
        viewModelScope.launch { repository.remove(id) }
    }

    /** 导入期间点亮 [importing]；结束后一定要熄掉，否则界面会一直停在「处理中」。 */
    private fun importing(block: suspend () -> Subscription?) {
        viewModelScope.launch {
            importing.value = true
            try {
                block()
            } finally {
                importing.value = false
            }
        }
    }

    private companion object {
        /** 页面切走超过这个时间就停止收集，回来再重新订阅 —— 省的是一个常驻的协程。 */
        const val StopTimeoutMs = 5_000L
    }
}
