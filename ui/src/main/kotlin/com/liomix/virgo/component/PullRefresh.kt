package com.liomix.virgo.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Space

/**
 * 下拉刷新：容器 + 指示器。
 *
 * 指示器是一个**圆底加一圈进度环**，不是 Material 默认那个带箭头的圆。
 * 默认那颗表达的是「再拉一点就到阈值」这个操作提示；而下拉不是需要教学的动作 ——
 * 用户想的是「把内容拽下来看看有没有新的」。一个指着下方的箭头读起来像个按钮。
 * 环只表达两件事：在拉（弧长跟手）、在刷（自己转）。
 *
 * 拉不到 10% 不显现：手指刚碰上就冒出一整块圆，像误触。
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
                    .windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                    .padding(top = Space.sm),
            )
        },
        content = content,
    )
}

/**
 * 圆底 + 进度环。
 *
 * [fraction] 是 lambda 而不是 Float：下拉距离每帧都在变，组合期读它会让整页跟着重组；
 * 读值放进 `graphicsLayer` 与进度参数里，每帧变的只是绘制。刷新中它已经归零，
 * 所以那时不读它 —— 不读就不会把「刷新中」也拖回每帧重组。
 */
@Composable
private fun Indicator(
    fraction: () -> Float,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.graphicsLayer {
            val appear = if (isRefreshing) 1f else ((fraction() - AppearThreshold) / (1f - AppearThreshold)).coerceIn(0f, 1f)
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

/** 下拉多少之后指示器才开始显现。 */
private const val AppearThreshold = 0.1f

/** 刚显现时缩到这一档，随下拉长到 1。 */
private const val MinScale = 0.72f

/** 圆底直径：托得住 22dp 的环，又不至于像个按钮。 */
private val IndicatorSize = 44.dp

/** 环直径：给圆底留 11dp 的边，与粗描边的比例才顺眼。 */
private val RingSize = 22.dp

private val RingStroke = 2.5.dp
