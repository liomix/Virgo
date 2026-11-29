package com.liomix.virgo.feature.subscription

import android.net.Uri
import androidx.compose.runtime.Immutable

/**
 * 订阅页能对数据做的所有事，收成一份。
 *
 * ## 为什么不是七个参数
 *
 * 页面有导入（文件 / 链接 / 扫码）、换位、保存、删除、刷新六件事。逐个当参数传，
 * 调用点会变成一长串没有名字的 lambda，读的人得数位置才知道哪个是哪个；
 * 加一件事还要改三处签名。收成一个值之后，页面只认「动作」这一件事，
 * 接线层（`SubscriptionRoute`）一次装好。
 *
 * ## 为什么是函数而不是 ViewModel
 *
 * 页面不认识 ViewModel：它只需要「点这里会发生什么」。这也让 `@Preview` 不必造一个
 * 带 `Application` 的 ViewModel —— 全填空实现就能看版式。
 *
 * 实例由接线层 `remember` 住：里面装的是方法引用，每次重组都新建一份的话，
 * 页面里所有拿它当 key 的手势与 effect 都会跟着重启。
 *
 * @param importUrl 从链接导入：地址、名称、UA
 * @param importFile 从本地文件导入
 * @param importQr 扫码结果导入
 * @param move 换位：`from` 与 `to` 都是列表下标，可跨多格
 * @param save 保存编辑面板里的改动
 * @param delete 删除一条
 * @param refresh 立刻拉一次用量
 */
@Immutable
data class SubscriptionActions(
    val importUrl: (url: String, name: String?, userAgent: String?) -> Unit,
    val importFile: (Uri) -> Unit,
    val importQr: (text: String) -> Unit,
    val move: (from: Int, to: Int) -> Unit,
    val save: (id: String, name: String, url: String, userAgent: String?) -> Unit,
    val delete: (id: String) -> Unit,
    val refresh: (id: String) -> Unit,
    /** 下拉刷新全部：把每一条远程订阅都问一遍。 */
    val refreshAll: () -> Unit,
) {
    companion object {
        /** 什么都没有发生的一份。`@Preview` 与截图用，不进生产路径。 */
        val None = SubscriptionActions(
            importUrl = { _, _, _ -> },
            importFile = {},
            importQr = {},
            move = { _, _ -> },
            save = { _, _, _, _ -> },
            delete = {},
            refresh = {},
            refreshAll = {},
        )
    }
}
