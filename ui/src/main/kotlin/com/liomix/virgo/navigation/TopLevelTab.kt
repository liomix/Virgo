package com.liomix.virgo.navigation

import androidx.annotation.RawRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.TabBarItem
import com.liomix.virgo.ui.R

/**
 * 顶级 tab：顺序、文案、图标、强调项**只在这里定义一次**。
 *
 * ## 为什么不叫 Destination、也不带 route
 *
 * 顶级页面由 `HorizontalPager` 承载，页序就是枚举顺序 —— 没有路由字符串参与，
 * 也就没有可以漂移的第二份真相。名字叫 tab 而不是 destination，是因为它此刻
 * 只描述"底栏上的一格"，不是导航图上的一个节点。
 *
 * 等第一个**二级页面**出现（设置里的子页、详情页），导航会重新需要 route 与 graph：
 * 那时在 `navigation/` 下加回集中的路由表，Pager 变成其中一个目的地，
 * 这份枚举再把 route 字段补上 —— 而不是现在留一个没人读的字段空转。
 *
 * 加一个 tab = 这里加一行，底栏与翻页自动跟上。
 */
enum class TopLevelTab(
    val label: String,
    @RawRes val iconRes: Int,
    /** 强调项：底栏渲染成实心圆，选中时持续循环播放。 */
    val emphasized: Boolean = false,
    /** 单项图标尺寸覆盖：素材画板留白不同，用它把视觉大小拉平。 */
    val iconSize: Dp? = null,
) {
    Detect("检测", R.raw.detect),
    Subscription("订阅", R.raw.subscription),
    Home("首页", R.raw.home, emphasized = true),
    Proxy("代理", R.raw.proxy),
    Settings("设置", R.raw.settings, iconSize = 36.dp),
    ;

    companion object {
        /** 启动落在首页：它在正中，也是应用的入口。 */
        val Start: TopLevelTab = Home

        /** 交给 [com.liomix.virgo.component.TabBar] 的配置，顺序即底栏从左到右。 */
        fun tabBarItems(): List<TabBarItem> = entries.map {
            TabBarItem(
                label = it.label,
                iconRes = it.iconRes,
                emphasized = it.emphasized,
                iconSize = it.iconSize,
            )
        }
    }
}
