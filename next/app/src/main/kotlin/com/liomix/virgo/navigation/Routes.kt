package com.liomix.virgo.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * 导航路由。Navigation 3 要求 key 可序列化 —— 返回栈会走 rememberSerializable
 * 存进实例状态，进程被回收后仍能原样恢复。
 */
@Serializable
data object HomeRoute : NavKey

@Serializable
data object NodeRoute : NavKey

@Serializable
data object SettingsRoute : NavKey

/** 底部导航的顶级目的地（从左到右）。 */
val topLevelRoutes: Set<NavKey> = linkedSetOf(HomeRoute, NodeRoute, SettingsRoute)
