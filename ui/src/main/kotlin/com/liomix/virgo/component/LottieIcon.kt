package com.liomix.virgo.component

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.airbnb.lottie.LottieProperty
import com.airbnb.lottie.SimpleColorFilter
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.LottieDynamicProperties
import com.airbnb.lottie.compose.LottieDynamicProperty
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.airbnb.lottie.model.KeyPath

/**
 * 动画图标：把一份 lottie json 播放成「图标」。
 *
 * 它只负责「放一个动画」，不含文案、不含居中容器 —— 排版由调用方决定
 * （`Box(Modifier.fillMaxSize(), Alignment.Center)`，或直接塞进卡片角落）。
 *
 * ## 资源在哪
 *
 * json 放在本模块 `res/raw/`，调用点直接传 `R.raw.xxx`：
 *
 * ```kotlin
 * LottieIcon(rawRes = R.raw.loading, size = 96.dp, themed = false)
 * ```
 *
 * 传 `@RawRes Int` 而不是 asset 路径或 `LottieCompositionSpec`：资源名有编译期检查，
 * 写错在构建时就暴露；也不会把 lottie 的类型漏到模块的公开 API 上。
 * lottie 内部按资源 id 缓存解析结果，同一份 json 在多处使用不会重复解析。
 *
 * ## 颜色
 *
 * [tint] 默认取 `LocalContentColor`。外部素材（Telegram、LottieFiles 上大量现成的）
 * 基本是纯白或纯黑的单色图形，直接用会在浅色 / 深色主题的其中一边彻底看不见，
 * 所以默认「整份动画统一染色」，靠 colorFilter 实现，不需要改 json。
 * 传 `null` 保留 json 原色，适合本身自带配色的动画。
 *
 * ## 性能
 *
 * - 进度用 lambda 形式传（`progress = { state.progress }`），读取发生在**绘制阶段**：
 *   每帧只重绘，不重组、不重新测量。
 * - 跟随生命周期：页面退到后台（`ON_STOP`）就停表，不在看不见的地方空转。
 *
 * @param rawRes 动画资源。
 * @param modifier 外部修饰符；尺寸类修饰符写在 [size] 之前即可覆盖默认大小。
 * @param size 动画边长，默认 24dp。画布非正方形的动画按
 *   `ContentScale.Fit` 居中缩放，不会被拉变形。
 * @param tint 统一染色；`null` 表示不染。
 * @param themed 是否由主题接管颜色。`false` 时忽略 [tint]，保留 json 原色 ——
 *   适合本身带配色的素材。判定「染不染」只看这一个开关，
 *   不再靠 `tint = null` 这种隐式写法区分「有意保留」和「忘了传」。
 * @param tintLayers 只染这些图层（按 json 里的图层名）。`null` = 全部图层。
 * @param tints 按图层分组染色（每个分组一个颜色），优先于 [tint] / [tintLayers]。
 *   用于真正的多色素材：例如「绿圆 + 白字」需要两种颜色同时存在。
 * @param speed 播放倍速，`0.5f` 让细节更清楚，`2f` 让慢动画不显得拖沓。
 * @param iterations 播放次数。默认只播一次：这个组件的绝大多数用处是**图标**，
 *   而图标是符号不是演出，一直循环会把注意力从它所在的内容上拽走。
 *   需要常驻动效的插画（空状态、加载中）显式传 [LottieConstants.IterateForever]。
 * @param idleProgress 不播放时停在哪一帧（0 = 首帧，1 = 末帧）。`null` 表示保持当前进度。
 *   有些素材的首帧是"缩小状态"（入场动画从 8% 缩放起），静止在首帧会看起来比同类图标小一圈，
 *   这种素材应传 `1f` 让它静止在末帧。
 * @param playing 是否正在播放。传 `false` 停在当前帧 —— 想回到首帧就换个 `key` 重建
 *   （「刷新中播放、刷新完回到静止图标」就是这种用法）。
 * @param progress 可选：由调用方直接给进度（0..1）。传了它就不再内部计时，
 *   [playing] / [iterations] / [idleProgress] 都不起作用 —— 用于"要自己控制节奏"的场合
 *   （比如跟着某个状态一遍遍循环）。它的读取发生在绘制阶段，可以是动画状态。
 * @param zoom 画布留白补偿。素材的画布常常比图形大一圈（`add.json` 是 36×36 的画布，
 *   图形只占中间约 16.7），按原样填进 [size] 就会显得小了一号。传 36/16.7 把那圈空白
 *   放大出去，图形才真的占满 [size]；溢出画布的部分会被裁掉 —— 那里本来就是空的。
 * @param contentDescription 无障碍描述。默认 `null` = 纯装饰不朗读；
 *   全屏加载页建议传「加载中」，列表里的小动画保持 `null`，避免读屏反复播报。
 */
@Composable
fun LottieIcon(
    @RawRes rawRes: Int,
    modifier: Modifier = Modifier,
    size: Dp = LottieIconDefaults.Size,
    tint: Color? = LocalContentColor.current,
    themed: Boolean = true,
    tintLayers: List<String>? = null,
    tints: List<LottieTint>? = null,
    speed: Float = LottieIconDefaults.Speed,
    iterations: Int = 1,
    playing: Boolean = true,
    progress: (() -> Float)? = null,
    idleProgress: Float? = null,
    zoom: Float = 1f,
    contentDescription: String? = null,
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(rawRes))

    // 后台不跑帧：Compose 的帧时钟在窗口不可见时未必停，动画仍会持续算进度。
    var started by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> started = true
                Lifecycle.Event.ON_STOP -> started = false
                else -> Unit
            }
        }
        // 首次组合时页面可能已经是 STARTED，状态机不会补发 ON_START；
        // 按当前状态初始化比等事件更直接。
        started = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 这里**不能**写成 `by`：那会把当前帧读进组合阶段，动画每跑一帧就重组一次。
    // 持有状态对象、在 `progress` lambda 里取值，读取才发生在绘制阶段。
    val state = animateLottieCompositionAsState(
        composition = composition,
        // 三个开关：`started` 是「页面在前台」，`playing` 是「这一帧该不该动」，
        // 而调用方自己给了进度时这里必须停表 —— 两条时间线同时改一个进度只会互相打架。
        isPlaying = progress == null && started && playing,
        // lottie 内部对非有限值会抛 require，这里兜一下，避免调用方传错直接崩。
        speed = if (speed.isFinite()) speed else LottieIconDefaults.Speed,
        iterations = iterations,
    )

    // `themed = false` 时完全交出主题控制权：json 里是什么色就画什么色。
    val effectiveTint = if (themed) tint else null

    LottieAnimation(
        composition = composition,
        progress = {
            progress?.invoke() ?: run {
                // 不播时可选固定到某一帧：静止在首帧还是末帧，决定这个图标"长成什么样"。
                if (!playing && idleProgress != null) idleProgress else state.progress
            }
        },
        modifier = modifier
            .size(size)
            // 放大只影响绘制、不影响布局：图标仍占 size 那么大，只是画得更满。
            .graphicsLayer {
                scaleX = zoom
                scaleY = zoom
                clip = zoom > 1f
            }
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
                // 参数与 SemanticsPropertyReceiver 同名，必须显式落到 receiver 上。
                contentDescription?.let { this.contentDescription = it }
            },
        dynamicProperties = rememberTintProperties(effectiveTint, tintLayers, tints),
        alignment = Alignment.Center,
        contentScale = ContentScale.Fit,
    )
}

/**
 * 把 [tint] 变成覆盖所有图层的 colorFilter。
 *
 * `**` 是 Lottie 的通配 keyPath，匹配任意层级；`COLOR_FILTER` 是唯一能一次性改掉
 * 全部填充色与描边色的属性（`COLOR` 只能按图层逐个指定，面对几十层的动画不现实）。
 */
@Composable
private fun rememberTintProperties(
    tint: Color?,
    layers: List<String>?,
    tints: List<LottieTint>?,
): LottieDynamicProperties? {
    // Unspecified 的 toArgb() 会落到不透明白色，等于把动画染成白色，宁可不染。
    val argb = if (tint == null || tint == Color.Unspecified) null else tint.toArgb()
    // remember 必须无条件调用：这里不提前 return，否则 tint 从 null 变成有值时槽位对不上。
    return remember(argb, layers, tints) {
        // 多色素材：每个分组用各自的颜色，比 [tint] 更细。
        if (tints != null) {
            return@remember LottieDynamicProperties(
                tints.flatMap { group ->
                    val filter = SimpleColorFilter(group.color.toArgb())
                    group.layers.map { layer ->
                        LottieDynamicProperty(
                            LottieProperty.COLOR_FILTER,
                            KeyPath(layer, "**"),
                            filter,
                        )
                    }
                },
            )
        }
        argb?.let { color ->
            val filter = SimpleColorFilter(color)
            // 指定图层时只染这些图层：多色素材（白圆 + 黑字）整份染会把两种颜色压成一种，
            // 图形就「糊」掉了。`**` 表示该图层下所有内容。
            val paths = layers?.map { KeyPath(it, "**") } ?: listOf(KeyPath("**"))
            LottieDynamicProperties(
                paths.map { path ->
                    LottieDynamicProperty(LottieProperty.COLOR_FILTER, path, filter)
                },
            )
        }
    }
}

/**
 * 一组图层的统一颜色。
 *
 * @param layers json 里的图层名（`nm`）。
 * @param color 这一组染成的颜色。
 */
@Immutable
data class LottieTint(
    val layers: List<String>,
    val color: Color,
)

/** [LottieIcon] 的默认值。 */
object LottieIconDefaults {
    /** 默认边长：24dp，比 `Icons` 的默认档大一号 —— 动画图标自身的留白会吃掉一圈。 */
    val Size: Dp = 24.dp

    /** 默认倍速，保持 json 作者设定的节奏。 */
    const val Speed: Float = 1f
}
