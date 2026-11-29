package com.liomix.virgo.navigation

/**
 * 路由表。
 *
 * 用字符串而不是类型安全路由：后者要引入 kotlinx-serialization 与对应的编译器插件，
 * 而这个 UI 层暂时只有三个顶级页面，字符串足够，且调试时一眼能看出当前在哪。
 */
object Routes {
    const val HOME = "home"
    const val NODE = "node"
    const val SETTINGS = "settings"

    /** 底部导航的顶级目的地（从左到右）。 */
    val topLevel: List<String> = listOf(HOME, NODE, SETTINGS)
}
