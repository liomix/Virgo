package com.liomix.virgo.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.ui.R

/**
 * 代理页顶栏：左边排序、中间订阅名、右边测速。
 *
 * ## 为什么是这三个
 *
 * 这一页要回答"现在看的是谁的节点、按什么顺序、有多快"。"是谁的"是标题，"按什么顺序"
 * 与"有多快"都可以就地操作 —— 于是三个东西并排一行，不用再占第二条控件带。
 * 模式（规则/全局/直连）是另一层语义，交给下面的 [RuleBar]。
 *
 * ## 两个图标为什么用 lottie
 *
 * `proxy_sort.json`（画布 512，图形 384×341）与 `proxy_speed_test.json`
 * （画布 512，图形 364×207）出自同一套素材：图形只占画布七成，直接塞进 24dp 会小一圈。
 * 所以这里的 `size` 与 `zoom` 是一对：`zoom` 补画布留白（[ProxyTopBarDefaults.SortZoom]
 * 等），`size` 补两枚图形之间的视觉重量 —— 测速那枚是扁的，框给大一点才和方形的那枚同重。
 *
 * 测速图标素材的方向是反的（表盘朝向左边），这里用一个水平镜像掰回来，
 * 而不是让每个调用点都记住这件事。
 *
 * ## 排序为什么是下拉而不是三个并排的字
 *
 * 顶栏只有一行，三个词摊开会把订阅名挤成一截。下拉只在被点开时占位，且它就在图标正下方
 * —— 手指按在哪儿、菜单就出现在哪儿。文字居中、宽度收窄，读起来是"一个选择器"，不是
 * "又一条工具栏"。
 *
 * @param title 订阅名。过长省略，它右侧的测速图标位置不变
 * @param sort 当前排序，决定下拉里哪一项是主色
 * @param onSortChange 选了另一档
 * @param testing 正在测速：测速图标持续播放且不可再点
 * @param onTest 点测速
 * @param enabled 没有节点时两个图标都退到不可用：这时候排序与测速都无处可施
 */
@Composable
fun ProxyTopBar(
    title: String,
    sort: ProxySort,
    onSortChange: (ProxySort) -> Unit,
    testing: Boolean,
    onTest: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var menuOpen by remember { mutableStateOf(false) }
    // 点一次排序图标就播一遍：图标自身是"按下去有回应"的唯一凭据 —— 菜单升起要等一帧，
    // 这一帧里如果什么都没动，会让人以为没点中。用计数当 key，播放器每次重建、从第 0 帧起。
    var sortPlays by remember { mutableIntStateOf(0) }
    val scheme = MaterialTheme.colorScheme

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(ProxyTopBarDefaults.Height)
            .padding(horizontal = Dimens.screenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 图标与下拉必须同在一个 Box 里：DropdownMenu 以父节点为锚点，
        // 放到外面就会跑到屏幕角落去。
        Box {
            BarIcon(
                onClick = {
                    sortPlays++
                    menuOpen = true
                },
                contentDescription = "排序",
                enabled = enabled,
            ) {
                key(sortPlays) {
                    LottieIcon(
                        rawRes = R.raw.proxy_sort,
                        size = ProxyTopBarDefaults.SortIconSize,
                        zoom = ProxyTopBarDefaults.SortZoom,
                        tint = if (menuOpen) scheme.primary else scheme.onSurfaceVariant,
                        // 素材是「画入」动画：第 0 帧还没成形，停在首帧等于没有图标。
                        // 所以静止取末帧，点按时从第 0 帧播到末帧 —— 起点和终点都是同一张图。
                        playing = sortPlays > 0,
                        iterations = 1,
                        idleProgress = 1f,
                    )
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                modifier = Modifier.width(ProxyTopBarDefaults.MenuWidth),
            ) {
                ProxySort.entries.forEach { item ->
                    val selected = item == sort
                    DropdownMenuItem(
                        text = {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) scheme.primary else scheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        },
                        onClick = {
                            menuOpen = false
                            if (!selected) onSortChange(item)
                        },
                    )
                }
            }
        }

        Spacer(Modifier.width(Space.sm))

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = scheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )

        Spacer(Modifier.width(Space.sm))

        BarIcon(
            onClick = onTest,
            contentDescription = "测速",
            enabled = enabled && !testing,
        ) {
            LottieIcon(
                rawRes = R.raw.proxy_speed_test,
                size = ProxyTopBarDefaults.SpeedIconSize,
                zoom = ProxyTopBarDefaults.SpeedZoom,
                tint = if (testing) scheme.primary else scheme.onSurfaceVariant,
                // 测的时候一直转：动画的长度就是这次测速的长度。测完停在首帧。
                playing = testing,
                iterations = if (testing) LottieConstants.IterateForever else 1,
                // 同上：首帧是缩小到 25%×15% 的起手式，停在那儿看起来就是"图标没了"。
                idleProgress = 1f,
                // 素材方向是反的，水平镜像掰回来。
                modifier = Modifier.graphicsLayer { scaleX = -1f },
            )
        }
    }
}

/**
 * 顶栏上的一枚图标动作：40dp 的可点区，里面放 22~26dp 的图形。
 *
 * 可点区比图形大一圈是必须的：顶栏里的图标视觉上只有二十几 dp，手指按不准那么小。
 */
@Composable
private fun BarIcon(
    onClick: () -> Unit,
    contentDescription: String,
    enabled: Boolean,
    content: @Composable () -> Unit,
) {
    // 参数与 semantics 的属性同名：先落成局部值，否则 lambda 里会赋给自己（是个空操作）。
    val description = contentDescription

    Box(
        modifier = Modifier
            .size(ProxyTopBarDefaults.TouchSize)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            )
            // 图标本身不带文字，读屏要知道这是哪一颗：只靠 onClickLabel 只是动作名。
            .semantics { this.contentDescription = description }
            .alpha(if (enabled) 1f else ProxyTopBarDefaults.DisabledAlpha),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** [ProxyTopBar] 的默认规格。 */
object ProxyTopBarDefaults {
    /** 栏高：与二级页顶栏同档，下面是规则栏，两者加起来仍是一条"页头"。 */
    val Height: Dp = 56.dp

    /** 图标可点区。 */
    val TouchSize: Dp = 40.dp

    /**
     * 排序图标边长。
     *
     * 它的图形是近乎方形的 384×341，`zoom = 512/384` 把画布留白放大出去，
     * 图形才真的占满这个框。
     */
    val SortIconSize: Dp = 19.dp

    /** 排序图标的画布补偿：512 / 384 ≈ 1.33。 */
    const val SortZoom = 1.33f

    /**
     * 测速图标边长。
     *
     * 它的图形是扁的（364×207）：同样按宽度填满之后，竖着只剩一半。框给到 26dp，
     * 它和旁边那颗方形图标才"看着一样大"。
     */
    val SpeedIconSize: Dp = 22.dp

    /** 测速图标的画布补偿：512 / 364 ≈ 1.41。 */
    const val SpeedZoom = 1.41f

    /** 下拉宽度：三个词够用，再宽就成一条横贯屏幕的菜单了。 */
    val MenuWidth: Dp = 108.dp

    /** 不可用时的整体浓度。 */
    const val DisabledAlpha = 0.4f
}
