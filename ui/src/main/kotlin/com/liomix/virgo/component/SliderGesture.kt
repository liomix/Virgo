package com.liomix.virgo.component

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * 横向拖动：按下即上报，之后跟手。
 *
 * 色相条与设置页的进度条共用这一套。拆成 `detectTapGestures` + `detectDragGestures`
 * 两个检测器时，按下那一下总有一方抢不到事件 —— 所以自己走一遍手势循环，
 * 把「点」和「拖」当成同一件事：先按下的位置算一次，之后每次移动再算一次。
 *
 * @param onX 回调当前手指的 x 与控件宽度（px）。比例怎么算、算到哪个量程，交给调用方。
 */
internal fun Modifier.horizontalDrag(onX: (x: Float, width: Int) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown()
        onX(down.position.x, size.width)
        drag(down.id) { change ->
            onX(change.position.x, size.width)
            change.consume()
        }
    }
}
