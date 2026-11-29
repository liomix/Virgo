package com.liomix.virgo.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 底部弹窗：从屏幕底部升起，可拖动，向下甩或点遮罩收起。
 *
 * ## 它是一层薄封装，不是自己画的抽屉
 *
 * 骨架交给 Material 的 `ModalBottomSheet`：拖拽与吸附、遮罩点击、返回键、
 * 与内部列表嵌套滚动的分工、键盘弹起时的让位、无障碍语义，这些都在里面。
 *
 * 之前这里是从另一个项目整段搬过来的手写实现（`Popup` + 固定高度 + `translationY` +
 * 自己算锚点与橡皮筋）。手感参数确实调得很细，但代价是每一条都要自己守：
 * 面板高度写死成最高锚点，内容少时下半屏空着；拖拽挂在整块面板上，里面的列表一滚
 * 面板就拖不动；窗口尺寸与键盘 inset 的关系还得自己接。「能用」与「可靠」之间的差距
 * 就在这里，而 Material 已经把后者做完了。
 *
 * ## 和 [BasePop] 的分工
 *
 * 要填表、要滚、要收起键盘的，走这里；只选一条、只确认一下的，走 [BasePop]。
 *
 * ## 关闭动画
 *
 * 调用方把 [expanded] 置 false 时不会「瞬间消失」：组件先 `hide()` 播完退下滑，
 * 再把自己从组合里摘掉。手势关闭则反过来 —— 面板滑完了才回调 [onDismissRequest]。
 *
 * @param expanded 是否展开
 * @param onDismissRequest 请求关闭：点遮罩、按返回键、向下拖出屏幕时调用。
 *   调用方应当把 [expanded] 置为 false
 * @param modifier 作用在面板上
 * @param content 面板内容。高度随内容走，内容超出一屏时请自己滚动
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomPop(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var mounted by remember { mutableStateOf(false) }
    // `skipPartiallyExpanded`：这类面板是「一次看完一张表」，停在半屏只会让人再拖一次。
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(expanded) {
        if (expanded) {
            mounted = true
        } else if (mounted) {
            // 先播完退场再拆：直接把 mounted 置 false 会让面板凭空消失。
            sheetState.hide()
            mounted = false
        }
    }

    if (!mounted) return

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = BottomPopDefaults.Shape,
        // 假毛玻璃：与 [GlassStyle.panel] 同一档浓度的半透明填充 + 一层柔和投影。
        // 真模糊要把背后画面录下来再糊（`backdrop-filter`），而面板背后压着遮罩，
        // 糊一块已经被压暗的画面和直接透它，肉眼分不出来 —— 不值得为它每帧一次离屏。
        //
        // 这个色同时也是 [InputBox] 的 containerColor 的来处：两者必须同一个值，
        // 标签才咬得断描边。面板 0.94 的浓度，实色与它差不到 6%，咬断处看不出接缝。
        containerColor = GlassStyle.panel().fill,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = BottomPopDefaults.ScrimAlpha),
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        PopWindowChrome()

        // 键盘：窗口已被调成「不随键盘缩放」（见 [PopWindowChrome]），所以由这里的
        // imePadding 把内容顶上去。窗口不缩放 + 只改这一层 padding = 键盘动画期间
        // 只有一次布局；之前窗口自己也缩，两套尺寸每帧各变一次，就是「一唤键盘就卡」。
        Column(modifier = Modifier.imePadding(), content = content)
    }
}

/** [BottomPop] 的固有规格。 */
object BottomPopDefaults {
    /**
     * 上沿圆角：只有上面两个角是圆的。
     *
     * 取 20dp 而不是对话框那档 `extraLarge`（28dp）：全宽面板上一圈 28 会显得「鼓起来」，
     * 像一只被吹胀的盒子；收到 20 才回到「一张有厚度的纸从底下抽出来」。
     */
    val Shape: Shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

    /** 遮罩浓度。与 [PopDefaults.ScrimAlpha] 同一档，两种浮层的深度不该分叉。 */
    const val ScrimAlpha = PopDefaults.ScrimAlpha
}
