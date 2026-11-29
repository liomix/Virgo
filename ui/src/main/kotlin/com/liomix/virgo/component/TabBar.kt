package com.liomix.virgo.component

import androidx.annotation.RawRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.designsystem.Space
import kotlin.math.max
import kotlin.math.min

/**
 * 标签栏的一项。
 *
 * @param label 文字标签；[emphasized] 为 true 时这段文字不显示，只留作可访问描述。
 * @param iconRes lottie 资源（`res/raw/` 里的 json）。`null` = 纯文字项（顶栏的模式切换用它）：
 *   没有图标的槽位要整块去掉，否则文字会被顶到栏底，与有图标的那一栏对不齐。
 * @param emphasized 强调项：渲染成一枚实心圆，且**持续循环播放**。底部导航的「首页」是这一档。
 *   必须是带图标的项，纯文字项没有可放进圆里的东西。
 * @param iconSize 覆盖默认图标尺寸。不同素材的画板留白不一样，用同一个值套所有图标会出现
 *   「数值一样大、看着不一样大」；哪个偏小就单独调它。
 */
@Immutable
data class TabBarItem(
    val label: String,
    @RawRes val iconRes: Int? = null,
    val emphasized: Boolean = false,
    val iconSize: Dp? = null,
)

/**
 * 标签栏：等宽图标 + **在各项之间滑动的胶囊指示器** + 可选的圆形强调项。
 *
 * ## 液体动效怎么来的
 *
 * 指示器不是一个跟着索引平移的硬块，而是**两条边各走一条弹性曲线**：
 * 前缘弹簧较硬、先走；后缘弹簧较软、拖在后面。两条边之间的差就是"被拉长"的那一段，
 * 停下时两边重合、缩回一格宽 —— 看起来像一滴液体被吸过去。
 *
 * 只用一个 `animateFloatAsState` 做整体位移不会有这个效果：那是一条平移的色块，
 * 边缘始终平行。
 *
 * ## 强调项不挂指示器
 *
 * 选中「首页」时指示器淡出：那一格已经有了一枚实心圆，再垫一层胶囊等于两个选中态。
 * 透明度跟着「当前选中项是不是强调项」走，切过去是渐隐而不是突跳。
 *
 * ## 播放节奏
 *
 * - 强调项：选中时无限循环 —— 它是入口，动效本身就是存在感；
 * - 其余项：选中时**只播一次**（`iterations = 1`），停在末帧。换页反馈一次就够；
 *   五个图标一起循环会让底栏每帧重绘，还会连带触发毛玻璃的整屏采集。
 *
 * @param selectedIndex 当前选中下标；组件不自己存选中态
 * @param onSelect 点击某项时回调下标
 * @param height 栏高，默认 64dp
 * @param glassStyle 毛玻璃材质；`null` 表示用 [containerColor] 纯色底
 */
@Composable
fun TabBar(
    items: List<TabBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = TabBarDefaults.Height,
    glassStyle: GlassStyle? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape: Shape = CircleShape,
) {
    val container = if (glassStyle != null) {
        Modifier.glass(glassStyle, shape)
    } else {
        Modifier
            .clip(shape)
            .background(containerColor, shape)
    }

    val selectedItem = items.getOrNull(selectedIndex)
    val indicatorVisible = selectedItem != null && !selectedItem.emphasized
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (indicatorVisible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tabIndicatorAlpha",
    )

    // 两条边：前缘快、后缘慢。差值就是被拉长的那段，也就是"液体"。
    val target = selectedIndex.toFloat()
    val leading by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "tabIndicatorLeading",
    )
    val trailing by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow),
        label = "tabIndicatorTrailing",
    )

    val indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = TabBarDefaults.IndicatorAlpha)

    Row(
        modifier = modifier
            .then(container)
            .height(height)
            .padding(horizontal = Space.sm)
            .drawBehind {
                if (items.isEmpty() || indicatorAlpha <= 0.01f) return@drawBehind
                // 扣掉项间距再等分，否则指示器会随索引累积偏移（5 项能差出 8dp）。
                val gap = Space.xxs.toPx()
                val itemWidth = (size.width - gap * (items.size - 1)) / items.size
                val stride = itemWidth + gap
                val left = min(leading, trailing) * stride
                val right = max(leading, trailing) * stride + itemWidth
                val inset = TabBarDefaults.IndicatorInset.toPx()
                drawRoundRect(
                    color = indicatorColor.copy(alpha = indicatorColor.alpha * indicatorAlpha),
                    topLeft = Offset(left + inset, inset),
                    size = Size((right - left) - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius((size.height - inset * 2) / 2f),
                )
            }
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            // 不要水波纹：底栏是常驻控件，灰块一闪会盖住底下的毛玻璃。
            // 点击反馈交给 lottie 自己（选中时那个图标会动一下）。
            val interaction = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = null,
                        onClick = { onSelect(index) },
                        role = Role.Tab,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (item.emphasized) {
                    EmphasisIcon(item = item, selected = selected)
                } else {
                    PlainTab(item = item, selected = selected)
                }
            }
        }
    }
}

@Composable
private fun PlainTab(item: TabBarItem, selected: Boolean) {
    val tint by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "tabTint",
    )

    // 起播标记与"第几次起播"是两件事：
    // - `started` 一旦为 true 就不再回落 —— 切走时动画要继续播完，而不是冻在半路；
    // - `epoch` 每次被选中都 +1，用它做 key 让这一项的播放器重建、从第 0 帧重新播。
    var started by remember { mutableStateOf(false) }
    var epoch by remember { mutableIntStateOf(0) }
    LaunchedEffect(selected) {
        if (selected) {
            started = true
            epoch += 1
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val iconRes = item.iconRes
        if (iconRes != null) {
            // 固定高度的槽位：各素材的 iconSize 不一样（设置那个要补偿 36dp），
            // 如果让图标自己撑高，文字会被顶下来，五项的基线就对不齐了。
            Box(
                modifier = Modifier.height(TabBarDefaults.IconSlotSize),
                contentAlignment = Alignment.Center,
            ) {
                key(epoch) {
                    LottieIcon(
                        rawRes = iconRes,
                        size = item.iconSize ?: TabBarDefaults.IconSize,
                        tint = tint,
                        // 只播一次：换页反馈一次就够，停在末帧。
                        iterations = 1,
                        playing = started,
                        // 没播过的项静止在末帧：部分素材的首帧是缩小状态，停在首帧会显得比同类小。
                        idleProgress = 1f,
                        contentDescription = null,
                    )
                }
            }
        }
        Text(
            text = item.label,
            // 纯文字项没有图标占位，用小一号的字会显得这一格是空的；带图标的仍用小字，
            // 免得文字比图标还抢眼。
            style = if (iconRes == null) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.labelSmall
            },
            color = tint,
            maxLines = 1,
        )
    }
}

/**
 * 强调项：实心圆。
 *
 * 圆底取 `onSurface`（日间近黑、夜间近白），图标取 `surface` —— 任一主题下两者互为反色，
 * 不需要判断日夜。选中时图标换主色，并加一圈同色细环：形状不动，状态可读。
 */
@Composable
private fun EmphasisIcon(item: TabBarItem, selected: Boolean) {
    // 强调项必须带图标：圆里没有别的东西可放。纯文字项走不到这条分支（调用方按 emphasized 分流），
    // 这里直接不画，比在圆里塞一段文字更像"坏了"要好。
    val iconRes = item.iconRes ?: return

    val circleColor = MaterialTheme.colorScheme.onSurface
    val iconColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surface
        },
        label = "tabEmphasisIcon",
    )
    val ringColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        label = "tabEmphasisRing",
    )

    Box(
        modifier = Modifier
            .size(TabBarDefaults.EmphasisSize)
            .clip(CircleShape)
            .background(circleColor)
            .then(
                if (ringColor.alpha > 0.01f) {
                    Modifier.border(2.dp, ringColor, CircleShape)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        LottieIcon(
            rawRes = iconRes,
            size = item.iconSize ?: TabBarDefaults.EmphasisIconSize,
            tint = iconColor,
            // 强调项是入口：选中时一直循环。
            iterations = LottieConstants.IterateForever,
            playing = selected,
            idleProgress = 1f,
            contentDescription = item.label,
        )
    }
}

/** [TabBar] 的默认规格。 */
object TabBarDefaults {
    /** 栏高：56dp。图标槽 36 + 文字 16 = 52，上下各留 2dp —— 够紧，又不至于贴边。 */
    val Height: Dp = 56.dp

    /** 普通项图标边长：26dp。比 24dp 的静态图标大一档 —— lottie 的画板留白会吃掉一部分。 */
    val IconSize: Dp = 26.dp

    /** 强调项的圆直径：比栏高矮 18dp，上下各留 9dp，像嵌在胶囊里而不是撑破它。 */
    val EmphasisSize: Dp = 46.dp

    /** 强调项圆内的图标边长：30dp。圆的直径没变，图标占得更满才压得住那枚黑底。 */
    val EmphasisIconSize: Dp = 30.dp

    /**
     * 普通项的图标槽位高度：取所有单项 iconSize 的上限。
     *
     * 图标在槽内居中，槽高固定 —— 这样补偿过尺寸的那一项不会把文字顶下去，
     * 五项的图标与文字基线始终对齐。
     */
    val IconSlotSize: Dp = 36.dp

    /** 指示器相对格子边缘的内缩。 */
    val IndicatorInset: Dp = 4.dp

    /** 指示器透明度：主色淡到能看见轮廓、又不压住图标。 */
    const val IndicatorAlpha = 0.14f
}
