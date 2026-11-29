package com.liomix.virgo.navigation

import androidx.annotation.RawRes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.TabBarItem
import com.liomix.virgo.feature.detect.navigation.DETECT_ROUTE
import com.liomix.virgo.feature.home.navigation.HOME_ROUTE
import com.liomix.virgo.feature.proxy.navigation.PROXY_ROUTE
import com.liomix.virgo.feature.settings.navigation.SETTINGS_ROUTE
import com.liomix.virgo.feature.subscription.navigation.SUBSCRIPTION_ROUTE
import com.liomix.virgo.ui.R

/**
 * 顶级目的地：底栏顺序、图标、文案、强调项**只有这一处定义**。
 *
 * 枚举顺序就是页面顺序，也就是 Pager 的页序 —— 加一个 tab 只需要在这里加一行，
 * 底栏和翻页会同步跟上。路由标识本身住在各 feature 的 `navigation/` 包里，
 * 这里只做聚合，不重复定义字符串。
 */
enum class TopLevelDestination(
    val route: String,
    val label: String,
    @RawRes val iconRes: Int,
    /** 强调项：底栏渲染成实心圆，且选中时持续循环播放。 */
    val emphasized: Boolean = false,
    /** 单项图标尺寸覆盖：素材画板留白不同，用它把视觉大小拉平。 */
    val iconSize: Dp? = null,
) {
    Detect(DETECT_ROUTE, "检测", R.raw.detect),
    Subscription(SUBSCRIPTION_ROUTE, "订阅", R.raw.subscription),
    Home(HOME_ROUTE, "首页", R.raw.home, emphasized = true),
    Proxy(PROXY_ROUTE, "代理", R.raw.proxy),
    Settings(SETTINGS_ROUTE, "设置", R.raw.settings, iconSize = 36.dp),
    ;

    companion object {
        /** 启动落在首页：它在正中，也是应用的入口。 */
        val Start: TopLevelDestination = Home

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
