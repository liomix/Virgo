package com.liomix.virgo.feature.proxy

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.ProxyTopBar
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.proxy.component.NodeCard
import com.liomix.virgo.feature.proxy.component.ProxySortBar
import com.liomix.virgo.layout.BaseScreenLayout
import com.liomix.virgo.layout.ListSlopKey
import com.liomix.virgo.layout.LocalScreenChrome
import com.liomix.virgo.layout.rememberStretchSlop
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.model.TunnelMode

/**
 * 代理页：模式、排序、一片节点区。三层从上到下，各自管一件事。
 *
 * ## 为什么节点区是"一片"而不是"每订阅一段"
 *
 * 同屏列出所有订阅的节点，用户要先在几百张卡里找到自己在用的那条订阅 —— 而"用哪条订阅"
 * 本来就是上一个页面（订阅页）已经决定过的事。这里只呈现那个决定的结果：一片，属于当前
 * 订阅，换订阅就整片换掉（见 [AnimatedContent] 与 `ProxyViewModel.section`）。
 *
 * 这样也才有"排序"这件事：排序是对**一片**节点说的。多片并列时，排序到底排哪片、
 * 每片要不要一起排，都会变成要跟用户解释的规则。
 *
 * ## 三层为什么这么排
 *
 * - 模式是整页语义（走规则 / 全走代理 / 全不走），必须最上面、随时可见；
 * - 排序只影响读法，放在模式下面、节点上面，手指扫过它才开始看列表；
 * - 节点是内容，占剩下的全部高度。
 *
 * ## 换订阅的动画
 *
 * 用 [AnimatedContent] 而不是让列表自己 diff：换订阅是"A 整片换成 B"，不是"删掉 12 张、
 * 加上 15 张"。淡出 + 轻微上移，读起来是"翻到下一片"。`contentKey` 钉在订阅 id 上 ——
 * 同一个订阅里测速结果回来（节点对象变了、id 没变）不该重播这段动画，否则每次测速
 * 整页闪一下。
 *
 * @param actions 页面能做的事，与外层解耦（见 [ProxyActions]）
 */
@Composable
fun ProxyScreen(
    state: ProxyUiState,
    actions: ProxyActions,
    modifier: Modifier = Modifier,
) {
    BaseScreenLayout(
        modifier = modifier,
        header = {
            Column {
                ProxyTopBar(mode = state.mode, onModeChange = actions.changeMode)
                // 没有订阅时排序无处可施：留着它只会让人以为上面那片空白是"排过之后的结果"。
                if (state.section != null) {
                    ProxySortBar(sort = state.sort, onSelect = actions.changeSort)
                }
            }
        },
    ) {
        AnimatedContent(
            targetState = state.section,
            modifier = Modifier.fillMaxSize(),
            contentKey = { it?.subscription?.id },
            transitionSpec = {
                (
                    fadeIn(tween(Motion.Medium)) +
                        slideInVertically(tween(Motion.Medium)) { height ->
                            height / SectionSlideDivisor
                        }
                    ).togetherWith(fadeOut(tween(Motion.Fast)))
            },
            label = "proxySection",
        ) { section ->
            if (section == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = "还没有订阅",
                        hint = "先在订阅页导入配置，节点会跟着订阅出现在这里",
                    )
                }
            } else {
                NodeList(section = section)
            }
        }
    }
}

/**
 * 一片节点区：一行"这是谁的节点"，然后是卡片。
 *
 * 列表的间距、左右边距、底部让位与 `BaseScreenList` 同一套 —— 这里没用它，是因为内容区
 * 要整个交给 [AnimatedContent]（切换动画得罩住整片，而不是罩住某一张卡）。
 */
@Composable
private fun NodeList(section: ProxySection) {
    // 要拿到视口高度才能给短列表补一段可滚的空白（见 rememberStretchSlop）。
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val listState = rememberLazyListState()
        val slop = rememberStretchSlop(listState, maxHeight)

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = Space.xs,
                // 最后一张卡要能滚到悬浮底栏之上。
                bottom = LocalScreenChrome.current.bottomInset + Space.xxl,
            ),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {
            item(key = SectionHeaderKey) { SectionHeader(section) }

            if (section.nodes.isEmpty()) {
                item(key = SectionEmptyKey) {
                    EmptyState(
                        title = "这个订阅还没有节点",
                        hint = "内核接进来之后，配置里的节点会整片出现在这里",
                    )
                }
            } else {
                items(section.nodes, key = { it.name }) { node ->
                    // 测速结果回来时延迟变了、卡片位置也可能变：让列表自己补一段位移动画，
                    // 而不是整片重排。
                    NodeCard(node = node, modifier = Modifier.animateItem())
                }
            }

            // 卡少时补一段空白：否则列表滚不动，骨架的拉扯感收不到手势。
            if (slop > 0.dp) {
                item(key = ListSlopKey) { Spacer(Modifier.height(slop)) }
            }
        }
    }
}

/** 一片节点的抬头：订阅名 + 节点数。换订阅时它和卡片一起换，用户才知道自己看的是谁的节点。 */
@Composable
private fun SectionHeader(section: ProxySection) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Space.xs, bottom = Space.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = section.subscription.name,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (section.nodes.isNotEmpty()) {
            Text(
                text = "${section.nodes.size} 个节点",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

/** 列表里的两个固定 key：抬头与空状态，都不参与换位、也不进节点序列。 */
private const val SectionHeaderKey = "virgo.proxy.section"
private const val SectionEmptyKey = "virgo.proxy.section.empty"

/** 切换时内容从下方滑入的比例：列表高 / 24 —— 屏幕上约 20~30dp，够看出"换了一片"，又不飘。 */
private const val SectionSlideDivisor = 24

/**
 * 代理页能做的事，收成一份。
 *
 * 与订阅页同一套写法：页面不认识 ViewModel，`@Preview` 填 [None] 就能看版式。
 */
@Immutable
data class ProxyActions(
    val changeMode: (TunnelMode) -> Unit,
    val changeSort: (ProxySort) -> Unit,
) {
    companion object {
        /** 什么都不发生的一份。`@Preview` 与截图用，不进生产路径。 */
        val None = ProxyActions(changeMode = {}, changeSort = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun ProxyScreenPreview() {
    VirgoTheme {
        ProxyScreen(
            state = ProxyUiState(
                sort = ProxySort.Delay,
                section = ProxySection(
                    subscription = PreviewSubscription,
                    nodes = PreviewNodes,
                ),
            ),
            actions = ProxyActions.None,
        )
    }
}

/** 预览用：一张卡片上的三种延迟（快 / 慢 / 没测过）与一张选中的卡都要出现。 */
private val PreviewNodes = listOf(
    ProxyNode(name = "🇭🇰 香港 01 · 家宽", type = "ss", delay = 42, selected = true),
    ProxyNode(name = "🇯🇵 日本 02 · 东京", type = "vmess", delay = 168),
    ProxyNode(name = "🇸🇬 新加坡 01", type = "trojan", delay = 486),
    ProxyNode(name = "🇺🇸 美国 03 · 洛杉矶", type = "hysteria2", delay = null),
)

private val PreviewSubscription = Subscription(
    id = "preview",
    name = "示例机场",
    url = "https://example.com/sub",
    source = Subscription.Source.Url,
    addedAt = 0L,
)
