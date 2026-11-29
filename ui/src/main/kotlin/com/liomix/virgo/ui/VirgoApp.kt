package com.liomix.virgo.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.liomix.virgo.designsystem.Appearance
import com.liomix.virgo.designsystem.AppearanceState
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.shell.VirgoShell

/**
 * 组合根：外观（明暗 / 色相 / 两处玻璃的浓度）在这里持有，界面树从这里往下。
 *
 * 为什么外观状态必须在这一层：换外观要重绘整棵树，持有者必须在 [VirgoTheme] 之上。
 * 挂在某个页面或 ViewModel 里，页面一退，用户调好的那套就没了。
 *
 * `rememberSaveable` 让它在转屏、进程被回收后仍然有效；**跨次启动**的持久化还没做 ——
 * 那要等服务层的偏好存储，届时把初值换成读取、在 `onChange` 里补一次写入，
 * 页面一行都不用改。
 *
 * 下发给页面的 [AppearanceState] 用无 key 的 `remember` 只建一次：它只持有读法与写法，
 * 值本身在 `appearance` 这个快照状态里。于是手势闭包、动画闭包永远读得到当前值，
 * 也不会因为「每次改都换新对象」而把整棵树的消费者一起拖着重绘。
 */
@Composable
fun VirgoApp() {
    var appearance by rememberSaveable(stateSaver = Appearance.Saver) {
        mutableStateOf(Appearance())
    }

    val state = remember {
        AppearanceState(read = { appearance }, onChange = { appearance = it })
    }

    CompositionLocalProvider(LocalAppearance provides state) {
        VirgoTheme(appearance = state.appearance) {
            VirgoShell()
        }
    }
}
