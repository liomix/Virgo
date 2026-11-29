package com.liomix.virgo.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.liomix.virgo.common.rememberShaker
import com.liomix.virgo.designsystem.Haptic
import com.liomix.virgo.designsystem.Space
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * 下拉刷新：容器 + 指示器 + 内容拉伸。
 *
 * **只在真的有数据要拉的页面用它。** 纯拉扯感是骨架（`BaseScreenLayout`）的能力，
 * 不归这个组件管 —— 每一页都套一个「刷新」容器，等于告诉用户每页都能拉出新东西。
 *
 * ## 为什么它自己也要拉伸
 *
 * 骨架在顶部下拉时会把内容沿顶边拉长，但这个组件会**先**把下拉吃掉（它要算进度），
 * 骨架的 connection 收到的是 0，什么都不会发生。所以拉长要在这里再做一次，
 * 而且读的是同一个 `distanceFraction` —— 手感才和别的页面一致。
 *
 * ## 为什么用 M3 的容器
 *
 * 系统那层 overscroll 拉伸只在滚动容器「还能滚」时派发，列表内容不满一屏时直接不派发；
 * 这个容器在顶部自己接管下拉，与内容长短无关。指示器与阈值也一并交给它。
 *
 * @param isRefreshing 由调用方给：它的真相在数据侧，不在手势侧
 * @param onRefresh 越过阈值松手时触发
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PullRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    val shaker = rememberShaker()

    // 拉满的那一下给个极轻的「咔哒」：指尖已经拉到头了，但阈值是个看不见的线，
    // 没有这一下，用户只能靠「松手之后有没有反应」反推自己拉够了没有。
    // 只在跨过阈值的那一刻响一次 —— 拉过头会一直停在 1 以上，不能每帧都震。
    LaunchedEffect(state) {
        snapshotFlow { state.distanceFraction >= 1f }
            .distinctUntilChanged()
            .collect { full -> if (full) shaker.shake(Haptic.Tick) }
    }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        state = state,
        indicator = {
            Indicator(
                fraction = { state.distanceFraction },
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    // 让开状态栏：刘海机上贴着屏幕顶端的那条弧会被吃掉一半。
                    // 骨架里已经避开过一次，这里对自己被独立使用的场景兜底。
                    .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                    .padding(top = Space.sm),
            )
        },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val pulled = state.distanceFraction.coerceIn(0f, 1f)
                    scaleY = 1f + pulled * PullStretchRatio
                    transformOrigin = TransformOrigin(0.5f, 0f)
                },
        ) {
            content()
        }
    }
}

/**
 * 圆底 + 进度环。
 *
 * [fraction] 是 lambda 而不是 Float：下拉距离每帧都在变，组合期读它会让整页跟着重组；
 * 读值放进 `graphicsLayer` 与进度参数里，每帧变的只是绘制。刷新中它已经归零，
 * 所以那时不读它 —— 不读就不会把「刷新中」也拖回每帧重组。
 *
 * 不用 M3 默认那个带箭头的圆：箭头表达的是「再拉一点就到阈值」这个操作提示，
 * 而下拉不是需要教学的动作。环只表达两件事：在拉（弧长跟手）、在刷（自己转）。
 */
@Composable
private fun Indicator(
    fraction: () -> Float,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.graphicsLayer {
            val appear = if (isRefreshing) {
                1f
            } else {
                ((fraction() - AppearThreshold) / (1f - AppearThreshold)).coerceIn(0f, 1f)
            }
            alpha = appear
            val scale = MinScale + (1f - MinScale) * appear
            scaleX = scale
            scaleY = scale
        },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Box(modifier = Modifier.size(IndicatorSize), contentAlignment = Alignment.Center) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(RingSize),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    strokeWidth = RingStroke,
                )
            } else {
                CircularProgressIndicator(
                    progress = { fraction().coerceIn(0f, 1f) },
                    modifier = Modifier.size(RingSize),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    strokeWidth = RingStroke,
                )
            }
        }
    }
}

/** 拉到底（阈值）时的纵向拉伸比例。再多就拉出可见的变形了。 */
private const val PullStretchRatio = 0.04f

/** 下拉多少之后指示器才开始显现。 */
private const val AppearThreshold = 0.1f

/** 刚显现时缩到这一档，随下拉长到 1。 */
private const val MinScale = 0.72f

/** 圆底直径：托得住 22dp 的环，又不至于像个按钮。 */
private val IndicatorSize = 44.dp

/** 环直径：给圆底留 11dp 的边，与粗描边的比例才顺眼。 */
private val RingSize = 22.dp

private val RingStroke = 2.5.dp
