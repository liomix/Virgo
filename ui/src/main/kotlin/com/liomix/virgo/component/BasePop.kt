package com.liomix.virgo.component

import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space

/**
 * 居中弹层：遮罩 + 一块玻璃面板，内容由调用方填。
 *
 * ## 它是「轻」的那一种浮层
 *
 * 与 [BottomPop] 分工：要拖拽、要占大半个屏幕、内容会滚动、带输入框的，走底部面板；
 * 只是「确认一下」「选一条」的，走这里。居中、短、一次看完 —— 用户不需要追着它走。
 *
 * ## 为什么走独立窗口
 *
 * 画在页面里的浮层拿不到整块屏幕：页面被骨架让出了状态栏、被外壳让出了底栏，
 * 遮罩就只能铺在中间那块矩形上，两条没变暗的边把「矩形」暴露出来。
 * `Popup` 是独立窗口，遮罩从屏幕算起，也压得住外壳画的底栏。
 *
 * ## 为什么是「假」毛玻璃
 *
 * 真毛玻璃要把背后的画面录下来再糊进面板形状里（`backdrop-filter`），代价是每帧一次离屏，
 * 而且要求宿主已经把背景录进 [BackdropState] —— 换个页面、换个层级就取不到，退化成半透明。
 *
 * 弹层前面还压着一层遮罩：背后的画面已经被压暗过一次，再糊一遍几乎看不出来。
 * 与其为一个看不到的差别付出这份代价与依赖，不如就用「半透明填充 + 发丝边 + 投影」——
 * 与 [ToastHost] 同一套，也和卡片、底栏读起来是同一种材料。
 *
 * ## 用法
 *
 * ```kotlin
 * BasePop(visible = asking, onDismiss = { asking = false }) {
 *     Text("确定退出？")
 *     Row { Button("取消", …); Button("退出", …) }
 * }
 * ```
 *
 * 点遮罩、按返回键都会 [onDismiss]；点面板本身不会（面板把点击吃掉了）。
 *
 * @param visible 是否显示；进出都有动画，内容在关闭动画期间仍然会被绘制
 * @param onDismiss 关闭请求（遮罩、返回键）
 * @param content 面板内容。自带内边距，内容里不用再补
 */
@Composable
fun BasePop(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 退场动画跑完之前不能拆掉 Popup，否则面板会瞬间消失。
    var mounted by remember { mutableStateOf(false) }
    // 0 = 完全收起，1 = 完全展开。居中弹层没有拖拽，一条进度就够。
    val progress = remember { Animatable(0f) }
    val dismissAction by rememberUpdatedState(onDismiss)

    LaunchedEffect(visible) {
        if (visible) {
            mounted = true
            progress.animateTo(1f, tween(Motion.Medium, easing = Motion.Emphasized))
        } else {
            progress.animateTo(0f, tween(Motion.Fast))
            mounted = false
        }
    }

    if (!mounted) return

    val shape = MaterialTheme.shapes.extraLarge
    val scrimColor = MaterialTheme.colorScheme.scrim
    // 阴影不取纯黑：24dp 的纯黑在浅色底上会糊出一圈脏灰，看着像面板边缘没擦干净。
    // 压到三成浓度、跟着 scrim 走，深色主题下自然淡到几乎看不见 —— 那时靠色差分层。
    val shadowColor = scrimColor.copy(alpha = PopDefaults.ShadowAlpha)

    Dialog(
        onDismissRequest = { dismissAction() },
        properties = DialogProperties(
            // 占满整个窗口：遮罩要铺到状态栏与底栏上去，缩在中间就成了「一块黑区」。
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            // 遮罩已经铺满，点「外面」这件事不存在；交给我们自己的遮罩处理，
            // 免得两套关闭逻辑打架。
            dismissOnClickOutside = false,
        ),
    ) {
        // 系统给 Dialog 的那层 dim 要关掉：我们自己在框内画遮罩，两层叠起来会黑一倍，
        // 而且 dim 是「窗口一出现就到位」的，没有渐入 —— 那一下正是打开时的闪黑。
        DialogWindowChrome()

        Box(
            modifier = modifier
                .fillMaxSize()
                // 面板里有输入框时，键盘要把它顶上去而不是压住。
                .imePadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    // 遮罩透明度跟着进度走，读取发生在绘制阶段：整段动画只重绘、不重组。
                    .drawBehind {
                        val value = progress.value.coerceIn(0f, 1f)
                        if (value > 0f) {
                            drawRect(scrimColor.copy(alpha = PopDefaults.ScrimAlpha * value))
                        }
                    }
                    .pointerInput(Unit) { detectTapGestures { dismissAction() } },
            )

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = Space.xl)
                    .graphicsLayer {
                        // 缩放与淡入一起做：只淡入像「凭空出现」，只缩放像「弹出来」。
                        val value = progress.value
                        alpha = value
                        val scale = PopDefaults.EnterScale + (1f - PopDefaults.EnterScale) * value
                        scaleX = scale
                        scaleY = scale
                    }
                    // 投影在外、填充在内：影子表达「浮起来」，玻璃表达「透」。
                    .shadow(
                        elevation = PopDefaults.ShadowElevation,
                        shape = shape,
                        clip = false,
                        ambientColor = shadowColor,
                        spotColor = shadowColor,
                    )
                    .glass(GlassStyle.raised(), shape)
                    .widthIn(max = PopDefaults.MaxWidth)
                    // 吃掉落在面板上的点击，否则它会穿透到下面的遮罩，点哪里都关掉了。
                    .pointerInput(Unit) { detectTapGestures { } }
                    .padding(horizontal = Space.xl, vertical = Space.lg),
                content = content,
            )
        }
    }
}

/**
 * 抹掉系统给 Dialog 窗口自带的装饰。
 *
 * 两件事：**dim** 与**窗口底色**。Compose 的 `Dialog` 默认带一层系统 dim，
 * 它是窗口出现的那一刻就满格的 —— 我们自己的遮罩还要从 0 渐入，两层叠在一起，
 * 打开的头几帧会看到一块不透光的黑区闪过去。关掉之后只留我们这一层，才谈得上渐变。
 *
 * Dialog 的窗口对象只能从内容自己的父 View 拿：`LocalView` 在 Dialog 里就是那个
 * 挂载点，它的 parent 实现了 [DialogWindowProvider]。
 */
@Composable
private fun DialogWindowChrome() {
    val view = LocalView.current
    LaunchedEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@LaunchedEffect
        window.setDimAmount(0f)
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
    }
}

/** [BasePop] 的默认规格。 */object PopDefaults {
    /** 遮罩浓度：够把后面压下去，又不至于把页面变成一块黑。 */
    const val ScrimAlpha = 0.32f

    /** 面板最大宽度：手机上撑满（左右各留 [Space.xl]），平板上不至于拉成一条横幅。 */
    val MaxWidth = 420.dp

    /** 浮起高度：弹层要比底栏更「高」，才读成压在最上面的一层。 */
    val ShadowElevation = 16.dp

    /** 阴影浓度。1.0 = 纯黑，0.3 = 只在边缘留一层「离开页面」的暗示。 */
    const val ShadowAlpha = 0.3f

    /** 进场起始缩放：从这一点「长」到 1。0.94 是不动声色的那一档。 */
    const val EnterScale = 0.94f
}
