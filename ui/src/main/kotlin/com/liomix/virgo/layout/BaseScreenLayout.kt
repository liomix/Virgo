package com.liomix.virgo.layout

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.defaultBackdrop
import kotlin.math.min

/**
 * 页面环境：外壳量出来的、页面需要知道的那几个值。
 *
 * 只有外壳知道「底栏占了多高、系统手势区有多厚」，页面不该各自去查一遍 ——
 * 各自查就会各自算错（有的漏掉底栏、有的重复加系统栏）。这里统一算一次，
 * 需要用到的地方从 [LocalScreenChrome] 读。
 */
@Immutable
data class ScreenChrome(
    /** 内容区底部被占掉的高度：底栏 + 系统导航区。 */
    val bottomInset: Dp,
)

val LocalScreenChrome = staticCompositionLocalOf { ScreenChrome(bottomInset = 0.dp) }

/**
 * 底栏占位高度，由 [com.liomix.virgo.navigation.TopLevelPager] 提供。
 *
 * 页面不需要知道"那是一条导航栏"，只需要知道"底下被占了多少"。
 * 二级页面没有底栏时传 [0.dp]，内容自然铺到底。
 */
val LocalBottomBarSpace = staticCompositionLocalOf<Dp> { 0.dp }

/**
 * 页面骨架。三件事只在这里做一次：
 *
 * 1. **WindowInsets**：状态栏由骨架让出（无论有没有顶栏，都只让这一次），底部把
 *    「系统导航区 + 底栏占位」合成一个值下发给内容，横屏挖孔则在两侧留出。
 *    页面不写任何 `statusBarsPadding` / `navigationBarsPadding`。
 * 2. **全局状态分发**：把上面算出来的 [ScreenChrome] 通过 CompositionLocal 下发，
 *    页面内的浮层对齐同一条基线，不必层层传参。
 * 3. **全局背景与底色**：默认铺主题 `background`；需要渐变/图片背景时传 [backgroundBrush]。
 *
 * ## 顶栏不在这里实现
 *
 * 布局只提供一个 [header] 插槽，顶栏本体在 `shell/TopBar.kt`。原因：
 * 顶栏是有语义的组件（返回键、标题、动作），而布局只管几何；把顶栏写进布局，
 * 等于强迫所有页面接受同一种顶栏，且布局层被迫认识"返回"这种导航概念。
 *
 * 顶级页面不传 header（身份由底栏表达），二级页面传 `header = { TopBar(...) }`。
 *
 * 内容区是一个 [BoxScope]：列表页用 [BaseScreenList]，表单、详情等自由布局直接用它。
 *
 * ## 拉扯感是骨架的事
 *
 * 每一页都能往下拽：内容从顶边被拉长、松手弹回（见 [StretchBox]）。它与「刷新」无关，
 * 是「手指拽了，界面得有反应」的基础反馈 —— 只有个别页面拽得动、别处拽不动，
 * 用户会以为是卡了。
 *
 * **刷新是组件**（[com.liomix.virgo.component.PullRefresh]），由真的需要拉数据的页面
 * 自己套在内容外面。骨架不掺和这件事：没有数据可拉的页面，不该出现一个「正在刷新」的环。
 *
 * @param header 顶部插槽：传了就在内容之上铺一条（通常是 shell 的 TopBar）。
 *   `null` 表示这个页面没有顶栏，内容直接从顶部开始。
 * @param backgroundBrush 全局背景；`null` 表示用默认背景（主题底色 + 一层主题色雾，
 *   见 [com.liomix.virgo.designsystem.defaultBackdrop]）
 */
@Composable
fun BaseScreenLayout(
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    backgroundBrush: Brush? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    // 两个 inset 只在这里各读一次：系统导航区（手势条）+ 外壳提供的底栏占位。
    val navigationBarHeight = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val bottomInset = navigationBarHeight + LocalBottomBarSpace.current

    // 先纯色、再色雾：背景刷子是半透明的，只画它就会透出窗口自己的底色。
    val backgroundModifier = Modifier
        .background(MaterialTheme.colorScheme.background)
        .background(backgroundBrush ?: defaultBackdrop())

    CompositionLocalProvider(LocalScreenChrome provides ScreenChrome(bottomInset)) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .then(backgroundModifier)
                // 状态栏一律由骨架让出：页面有没有顶栏，这里都只让这一次。
                .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                // 横屏挖孔/侧边手势区：纵向交给顶栏与底部留白，横向归这里。
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(WindowInsetsSides.Horizontal),
                ),
        ) {
            header?.invoke()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                // 故意**不**在这里扣掉底栏高度：内容要能从悬浮底栏下面滚过去，
                // 玻璃才有东西可模糊。让位交给内容自己（列表用 contentPadding 兜底）。
                StretchBox(modifier = Modifier.fillMaxSize()) {
                    content()
                }
            }
        }
    }
}

/**
 * 列表页骨架：一列卡片的页面都用它。
 *
 * 与 [BaseScreenLayout] 同一个实现，只是把内容区换成 `LazyColumn` 并给定统一间距，
 * 避免每个页面各写一遍 `contentPadding` / `Arrangement`。
 */
@Composable
fun BaseScreenList(
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    backgroundBrush: Brush? = null,
    content: LazyListScope.() -> Unit,
) {
    BaseScreenLayout(
        modifier = modifier,
        header = header,
        backgroundBrush = backgroundBrush,
    ) {
        // 要拿到视口高度才能算「内容还差多少才够一屏」，所以套一层 BoxWithConstraints。
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val listState = rememberLazyListState()
            val slop = rememberStretchSlop(listState, maxHeight)

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = Dimens.screenPadding,
                    end = Dimens.screenPadding,
                    top = Space.sm,
                    // 最后一项要能滚到悬浮底栏之上，所以底部留白 = 底栏占位 + 一点余量。
                    bottom = LocalScreenChrome.current.bottomInset + Space.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(Space.sm),
            ) {
                content()
                // 内容不满一屏时补一段空白，让列表始终可滚 1dp —— 见 [rememberStretchSlop]。
                if (slop > 0.dp) {
                    item(key = ListSlopKey) { Spacer(Modifier.height(slop)) }
                }
            }
        }
    }
}

/** 列表尾部那段「凑高度」的空白项。换位计算要把它排除在外。 */
internal const val ListSlopKey = "virgo.list.slop"

/**
 * 内容不满一屏时，列表尾部要补多高。
 *
 * ## 为什么需要它
 *
 * 骨架的拉扯感靠 `LazyColumn` 派发 overscroll 才能拿到手势，而 Compose 只在列表
 * **还能滚**的时候才派发。内容不满一屏时 `canScrollForward` 为假，一次都不派发 ——
 * 短列表于是「拉不动」，长短页面的手感就分叉了。
 *
 * 补一截空白让可滚范围恒大于 0，代价是滚到底还能再挪一点点（1dp，肉眼不可见）。
 * Mikomi 的骨架对 `Column + verticalScroll` 用的是 `heightIn(min = 视口 + 1dp)`，
 * 列表没有可整体垫高的对象，只能在尾部塞一项。
 *
 * ## 为什么不会抖
 *
 * 这一项自己也算在 `visibleItemsInfo` 里，直接求和会「越补越不够」。所以计算前先把它
 * 排除掉：补与不补算出来的是同一个数，补上之后不会又要求更多。
 */
@Composable
internal fun rememberStretchSlop(state: LazyListState, viewport: Dp): Dp {
    val density = LocalDensity.current
    val viewportPx = with(density) { viewport.toPx() }

    val slop = remember(state, viewportPx) {
        derivedStateOf {
            val info = state.layoutInfo
            computeStretchSlop(
                visible = info.visibleItemsInfo.map { SlopItem(it.key, it.offset, it.size) },
                totalCount = info.totalItemsCount,
                beforePadding = info.beforeContentPadding,
                afterPadding = info.afterContentPadding,
                viewportPx = viewportPx,
                density = density,
            )
        }
    }
    return slop.value
}

/**
 * 网格版的同一件事。
 *
 * `LazyGridState` 的可见项信息是另一套类型（`LazyGridItemInfo`），但"还差多少才够一屏"
 * 这个算法一模一样：一个两列的网格，一行里的两格共享同一个 `offset`，末行也是
 * `offset + size`，所以它套用同一公式就是对的。两处共用 [computeStretchSlop]，
 * 不各写一份，否则以后调补白规则会只改一处。
 */
@Composable
internal fun rememberStretchSlop(state: LazyGridState, viewport: Dp): Dp {
    val density = LocalDensity.current
    val viewportPx = with(density) { viewport.toPx() }

    val slop = remember(state, viewportPx) {
        derivedStateOf {
            val info = state.layoutInfo
            computeStretchSlop(
                // 网格项给的是 IntOffset / IntSize：纵向滚动只看 y 与 height。
                visible = info.visibleItemsInfo.map { SlopItem(it.key, it.offset.y, it.size.height) },
                totalCount = info.totalItemsCount,
                beforePadding = info.beforeContentPadding,
                afterPadding = info.afterContentPadding,
                viewportPx = viewportPx,
                density = density,
            )
        }
    }
    return slop.value
}

/** 计算用的最小可见项：列表项与网格项都先投影成它。 */
private class SlopItem(val key: Any, val offset: Int, val size: Int)

/**
 * 「内容不满一屏时还差多少」的唯一实现。
 *
 * 先排除尾部那段占位项：它自己也在 `visibleItemsInfo` 里，直接求和会「越补越不够」，
 * 补上之后又要求更多 —— 那正是列表抖动的来源。
 */
private fun computeStretchSlop(
    visible: List<SlopItem>,
    totalCount: Int,
    beforePadding: Int,
    afterPadding: Int,
    viewportPx: Float,
    density: Density,
): Dp {
    val hasSlop = visible.lastOrNull()?.key == ListSlopKey
    val real = if (hasSlop) visible.dropLast(1) else visible
    val expected = totalCount - if (hasSlop) 1 else 0

    // 还有条目在屏幕外 → 本来就滚得动，不需要补。
    if (real.isEmpty() || real.size != expected) return 0.dp

    val content = real.last().offset + real.last().size - real.first().offset
    val used = content + beforePadding + afterPadding
    val gap = viewportPx - used
    return if (gap > 0f) with(density) { (gap + 1f).toDp() } else 0.dp
}

/**
 * 拉扯感的实现：内容已经到顶、手指还在往下拽时，把整块内容沿 Y 轴**拉长**，松手弹回。
 *
 * ## 为什么在骨架里，而不是一个「下拉组件」
 *
 * 它不产生数据、不显示进度、不需要调用方参与 —— 它就是「手指拽了，界面得有反应」。
 * 做成组件意味着每页都要记得挂一次，漏挂的那页就拽不动；做成骨架意味着「有页面就有它」。
 *
 * 刷新是另一件事，由 [com.liomix.virgo.component.PullRefresh] 负责：那个组件会先把下拉
 * 吃掉（要算阈值与进度），所以有它的页面，这里的 connection 收到的是 0，两边不会打架。
 *
 * ## 为什么是拉伸而不是平移
 *
 * 平移看着像页面在往下滑走；把锚点钉在顶边、只放大 Y，才是「手指抓住了上面那块布」。
 * 4% 是上限：再多，卡片就拉出肉眼可见的纵向变形。
 *
 * ## 为什么记「原始距离」而不是每次增量乘系数
 *
 * 增量式阻尼会随拖动次数漂移：往回拖一点再往前拖，回不到原处。这里位移是 raw 的
 * 绝对值映射（[damp]），可逆，来回拖也一致。
 *
 * ## 为什么只改绘制
 *
 * 缩放写在 `graphicsLayer` 的 lambda 里，读取发生在绘制阶段 —— 手指每移动一像素，
 * 重绘一次，不重组、不重新测量列表。按常规写法改 padding 或布局，一次下拉就是上百次布局。
 */
@Composable
private fun StretchBox(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val range = with(density) { StretchRange.toPx() }
    val rawLimit = range * StretchOvershoot

    // 手指累计下拉的距离（px）。缩放由它映射出来。
    var raw by remember { mutableFloatStateOf(0f) }
    // 实际绘制用的缩放。只被绘制阶段读取。
    var scale by remember { mutableFloatStateOf(1f) }

    suspend fun settle() {
        animate(
            initialValue = raw,
            targetValue = 0f,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        ) { value, _ ->
            raw = value
            scale = stretchScale(value, range)
        }
    }

    val connection = remember(range, rawLimit) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // available.y < 0：手指往下拽，而列表已经没有可滚的距离 —— 到顶了。
                // 剩下的这段不给 overscroll 效果（列表页在内容不满一屏时根本没有），
                // 转成整块内容的拉伸。
                if (available.y < 0f && raw < rawLimit) {
                    raw = (raw - available.y).coerceAtMost(rawLimit)
                    scale = stretchScale(raw, range)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 手指往回推时先把拉出来的量收回去，收完才让列表自己滚 ——
                // 否则回推的第一下列表会先跳一下。
                if (available.y > 0f && raw > 0f) {
                    val consumed = min(raw, available.y)
                    raw -= consumed
                    scale = stretchScale(raw, range)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (raw > 0f) {
                    settle()
                    // 吃掉这次 fling：内容刚被弹回来，再让它惯性滚一下只会晃。
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    Box(modifier = modifier.nestedScroll(connection)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleY = scale
                    // 锚点钉在顶边：状态栏与顶栏不动，下面的内容一起被拽长。
                    transformOrigin = TransformOrigin(0.5f, 0f)
                },
        ) {
            content()
        }
    }
}

/** 位移 → 缩放。1 表示没拉动，[StretchRatio] 是拉满时的增量。 */
private fun stretchScale(raw: Float, range: Float): Float =
    1f + damp(raw, range) / range * StretchRatio

/**
 * 越界距离 → 实际位移：`d · (1 - 1 / (x·c/d + 1))`。
 *
 * 越拉收益越小，永远拉不满 [range]。与 Android 的 overscroll 是同一条曲线，
 * 手感上「拉得动但拉不远」。
 */
private fun damp(raw: Float, range: Float): Float {
    if (raw <= 0f) return 0f
    return range * (1f - 1f / (raw * StretchDamping / range + 1f))
}

/** 拉满时内容在纵向被拉长多少。再多就拉出可见的变形了。 */
private const val StretchRatio = 0.04f

/** 阻尼系数，越小越拉不动。0.55 与 Android 的 overscroll 手感一致。 */
private const val StretchDamping = 0.55f

/** raw 允许超过显示上限的倍数：给「越拉越沉」留出空间。 */
private const val StretchOvershoot = 3f

/** 位移的计量尺度：拉到这个距离之后基本拉不动了。 */
private val StretchRange = 180.dp
