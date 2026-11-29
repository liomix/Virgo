package com.liomix.virgo.data.store

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 界面偏好：只影响「怎么显示」的那几个开关。
 *
 * ## 为什么单独一份，而不塞进订阅数据
 *
 * 订阅是数据（谁、从哪来），这里是显示方式（名字怎么截、排序怎么排）。混在一起的话，
 * 换一份订阅就得把全局显示设置一起搬一遍，而且"这条订阅要不要过滤前缀"根本没有意义 ——
 * 用户说的是"我这一屏想看什么"。
 *
 * ## 为什么是 StateFlow 而不是 Compose 的 state
 *
 * 读它的不止一个页面（代理页读过滤开关，以后别的页也会读），而且要在页面组合之前就知道
 * 值 —— 所以真相放在这里，页面拿到的是一份只读的 `StateFlow`，写只走下面那几个方法。
 * 这样"改了设置但某一页没跟上"这种事在结构上不会发生。
 *
 * 落盘用 `SharedPreferences`：只有几个布尔值，不需要数据库，也不需要跨进程
 * （这些偏好只属于 :main 的界面）。
 */
class UiPreferences private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(FileName, Context.MODE_PRIVATE)

    private val _stripNodePrefix = MutableStateFlow(prefs.getBoolean(KeyStripNodePrefix, false))

    /**
     * 节点名前缀过滤：开启后，名字里第一个中文字符之前的部分不显示（国旗、机场缩写、"|" 之类）。
     *
     * 默认关：过滤是一种"重写用户数据"的动作，默认就该原样显示，让用户自己决定。
     */
    val stripNodePrefix: StateFlow<Boolean> = _stripNodePrefix.asStateFlow()

    fun setStripNodePrefix(enabled: Boolean) {
        if (_stripNodePrefix.value == enabled) return
        _stripNodePrefix.value = enabled
        prefs.edit().putBoolean(KeyStripNodePrefix, enabled).apply()
    }

    companion object {
        private const val FileName = "ui_preferences"
        private const val KeyStripNodePrefix = "strip_node_prefix"

        @Volatile
        private var instance: UiPreferences? = null

        fun instance(context: Context): UiPreferences =
            instance ?: synchronized(this) {
                instance ?: UiPreferences(context).also { instance = it }
            }
    }
}
