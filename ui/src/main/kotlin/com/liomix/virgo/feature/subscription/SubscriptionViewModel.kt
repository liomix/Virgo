package com.liomix.virgo.feature.subscription

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liomix.virgo.data.repository.ImportOutcome
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.repository.SubscriptionRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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

    // 进程内唯一的那一份：代理页以后读的是同一份列表，不会各拿一份快照再互相覆盖。
    private val repository = SubscriptionRepository.instance(application)
    private val importing = MutableStateFlow(false)

    /** 正在刷新的条目。界面靠它决定哪张卡的刷新图标该转。 */
    private val refreshing = MutableStateFlow<Set<String>>(emptySet())

    /** 「下拉刷新全部」正在进行。与上面那个分开，见 [SubscriptionUiState.refreshingAll]。 */
    private val refreshingAll = MutableStateFlow(false)

    val uiState: StateFlow<SubscriptionUiState> =
        combine(repository.items, importing, refreshing, refreshingAll) { items, busy, spinning, all ->
            SubscriptionUiState(
                items = items,
                importing = busy,
                refreshing = spinning,
                refreshingAll = all,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(StopTimeoutMs),
            initialValue = SubscriptionUiState(
                items = repository.items.value,
                refreshing = refreshing.value,
                refreshingAll = refreshingAll.value,
            ),
        )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /**
     * 从链接导入。
     *
     * 名称与 UA 是**导入时**的配置：它们描述「这条订阅以后怎么拉」，
     * 而不是「这一次拉取怎么发」。所以它们跟着条目落盘，而不是留在页面状态里。
     */
    fun importUrl(
        url: String,
        name: String? = null,
        userAgent: String? = null,
    ) = importing {
        report(
            repository.import(
                url = url,
                source = Subscription.Source.Url,
                name = name,
                userAgent = userAgent,
            ),
        )
    }

    /**
     * 扫码的结果当成一条地址导入。
     *
     * 先看它像不像地址：二维码里可能是一段聊天记录、一张名片、一个 Wi-Fi 配置，
     * 全当订阅塞进列表就多了一张永远更新失败的卡，比什么都不做更糟。
     */
    fun importQr(text: String) = importing {
        if (text.startsWith("http://") || text.startsWith("https://")) {
            report(repository.import(text, Subscription.Source.Qr))
        } else {
            say("这个二维码里不是订阅地址")
        }
    }

    fun importFile(uri: Uri) = importing {
        report(repository.importFile(uri))
    }

    /** 拖动换位不发提示：位置本身就在眼前，多说一句只是噪音。 */
    fun move(from: Int, to: Int) {
        viewModelScope.launch { repository.move(from, to) }
    }

    fun remove(id: String) {
        val name = repository.items.value.firstOrNull { it.id == id }?.name
        viewModelScope.launch {
            repository.remove(id)
            say(if (name != null) "已删除「$name」" else "已删除")
        }
    }

    /** 保存编辑面板里的改动。与导入不同，这里不点 [importing]：面板已经收起，用户不需要等。 */
    fun update(
        id: String,
        name: String,
        url: String,
        userAgent: String?,
    ) {
        viewModelScope.launch {
            val saved = repository.update(id, name, url, userAgent)
            say(if (saved) "已保存" else "地址不能为空")
        }
    }

    /**
     * 手动拉一次用量。
     *
     * 先把 id 记进 [refreshing] 再发起请求：图标要在按下的一瞬间就开始转，
     * 等请求回来了才转，用户会以为没点上。结束（成功或失败）一定要抹掉 ——
     * 否则那张卡会一直转下去。
     *
     * 结果也一定说出来：卡片上的数字变化很轻微，不说一句用户不知道这次点有没有用。
     */
    fun refresh(id: String) {
        if (id in refreshing.value) return
        viewModelScope.launch {
            refreshing.update { it + id }
            try {
                val item = repository.refresh(id)
                when {
                    item == null -> say("这条已经不在列表里了")
                    item.source == Subscription.Source.File -> say("本地订阅没有服务端可更新")
                    item.error == null -> say("已更新「${item.name}」")
                    else -> say("更新失败：${item.error}")
                }
            } finally {
                refreshing.update { it - id }
            }
        }
    }

    /**
     * 下拉刷新全部：把每一条远程订阅都问一遍。
     *
     * 串行跑而不是并发：几十条同时发请求既没必要，也会让服务端把我们当刷子；
     * 一串请求对用户来说就是「顶部那颗环转一会儿」。
     *
     * 结束一定说一句：只让环转完就消失，用户不知道到底成功了几条。
     */
    fun refreshAll() {
        if (refreshingAll.value) return
        viewModelScope.launch {
            refreshingAll.value = true
            try {
                val targets = repository.items.value.filter { it.source != Subscription.Source.File }
                if (targets.isEmpty()) {
                    say("没有可更新的订阅")
                    return@launch
                }
                val ids = targets.mapTo(HashSet()) { it.id }
                targets.forEach { repository.refresh(it.id) }
                val failed = repository.items.value.count { it.id in ids && it.error != null }
                say(
                    if (failed == 0) {
                        "已更新 ${targets.size} 条"
                    } else {
                        "${targets.size} 条中有 $failed 条更新失败"
                    },
                )
            } finally {
                refreshingAll.value = false
            }
        }
    }

    /**
     * 导入结果 → 一句话。
     *
     * 「加进去了但第一次没拉到」和「加进去了」要分开说：前者列表里会多一张标着错误的卡，
     * 不说清楚，用户会以为整个导入失败了，然后去点第二次。
     */
    private fun report(outcome: ImportOutcome) {
        when (outcome) {
            ImportOutcome.Invalid -> say("地址不能为空")
            is ImportOutcome.Duplicate -> say("「${outcome.subscription.name}」已经在列表里了")
            is ImportOutcome.Added -> {
                val item = outcome.subscription
                val reason = item.error
                say(
                    if (reason == null) {
                        "已添加「${item.name}」"
                    } else {
                        "已添加「${item.name}」，但更新失败：$reason"
                    },
                )
            }
        }
    }

    private fun say(text: String) {
        _messages.tryEmit(text)
    }

    /** 导入期间点亮 [importing]；结束后一定要熄掉，否则界面会一直停在「处理中」。 */
    private fun importing(block: suspend () -> Unit) {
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
