package com.liomix.virgo.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack

/**
 * 返回栈的唯一写入口。
 *
 * 栈本身交给 `rememberNavBackStack`：它把栈存在实例状态里，配置变更与
 * 进程死亡都能恢复。把写操作收在这里，是为了让"切 tab 不是压栈"这条不变量
 * 只写一遍。
 */
@Stable
class VirgoNavigator internal constructor(
    private val backStack: NavBackStack<NavKey>,
) {
    /** 当前返回栈的只读视图（`NavDisplay` 消费它）。 */
    val stack: List<NavKey> get() = backStack

    /** 栈顶目的地；栈永远非空。 */
    val current: NavKey get() = backStack.last()

    /** 还能不能返回。 */
    val canGoBack: Boolean get() = backStack.size > 1

    /**
     * 当前所属的顶级目的地（底部导航的选中项）。
     *
     * 栈里可能已经压了二级页面，此时选中项仍是它下面那个 tab。
     */
    val currentTopLevel: NavKey
        get() = backStack.lastOrNull { it in topLevelRoutes } ?: HomeRoute

    /**
     * 切换顶级目的地。
     *
     * 实现上不 clear() 再 add()：那会在两帧之间留下空栈，而 `NavDisplay` 遇到空栈
     * 直接抛 `backstack cannot be empty`。这里从尾部收缩到只剩一项，再原地换掉根。
     */
    fun selectTopLevel(destination: NavKey): Boolean {
        if (destination !in topLevelRoutes) return false
        if (backStack.size == 1 && backStack[0] == destination) return false
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        backStack[0] = destination
        return true
    }

    /** 返回上一页；已在根页面时返回 false，交给系统退出应用。 */
    fun goBack(): Boolean {
        if (!canGoBack) return false
        backStack.removeAt(backStack.lastIndex)
        return true
    }
}

/**
 * 当前组合树里的 [VirgoNavigator]。缺了就是装配错误，不提供默认值。
 */
val LocalNavigator = staticCompositionLocalOf<VirgoNavigator> {
    error("No VirgoNavigator provided：请在 VirgoNavHost 内部使用 LocalNavigator")
}

/**
 * 创建并记住一个可跨配置变更与进程死亡恢复的返回栈。
 */
@Composable
fun rememberVirgoNavigator(startDestination: NavKey = HomeRoute): VirgoNavigator {
    val backStack = rememberNavBackStack(startDestination)
    return remember(backStack) { VirgoNavigator(backStack) }
}
