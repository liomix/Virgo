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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.common.withoutNodePrefix
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.Loading
import com.liomix.virgo.component.ProxyTopBar
import com.liomix.virgo.component.PullRefresh
import com.liomix.virgo.component.RuleBar
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.proxy.component.MapCard
import com.liomix.virgo.feature.proxy.component.NodeCard
import com.liomix.virgo.feature.proxy.component.mapMarkersOf
import com.liomix.virgo.layout.BaseScreenLayout
import com.liomix.virgo.layout.ListSlopKey
import com.liomix.virgo.layout.LocalScreenChrome
import com.liomix.virgo.layout.rememberStretchSlop
import com.liomix.virgo.model.ProxySort
import com.liomix.virgo.model.TunnelMode

/**
 * 代理页：顶栏（排序 / 订阅名 / 测速）→ 规则栏 → 地图（固定）→ 一片节点。
 *
 * ## 为什么页头是两行
 *
 * 第一行回答"看谁的节点、按什么顺序、快不快"，第二行回答"现在是什么模式"。这两组问题
 * 都不是同一层的意思：上一行是对**这一个订阅**的读法与动作，下一行是对**整条隧道**的语义。
 * 挤成一行会让"排序"和"规则"看起来是同类的东西。
 *
 * 顶栏与规则栏都在 `header` 插槽里，所以列表滚动时它们不动 —— 排序与模式是随时要用到的
 * 两个开关，滚到第 20 个节点才发现它们跟着滚走了，就得先滚回顶部。
 *
 * ## 四种状态，各有各的画法
 *
 * - 没有订阅：让用户先回去导入；
 * - 正在读配置且还没有节点：转圈（[Loading]，等太久自己换成重试）；
 * - 读失败了：一句原因 + 重试，别让用户对着空白猜；
 * - 有节点：网格。下拉**重测延迟**（还没读到节点时才退化成重读配置）—— 指示器浮在顶栏之上，
 *   内容照旧不清屏。
 *
 * 地图不属于这四种状态里的任何一种：它在页头，四种状态下都在（没有订阅时整页连页头一起
 * 没有意义，所以那时不画）。
 *
 * @param actions 页面能做的事，与外层解耦（见 [ProxyActions]）
 */
@Composable
fun ProxyScreen(
    state: ProxyUiState,
    actions: ProxyActions,
    modifier: Modifier = Modifier,
) {
    // 下拉刷新要能压到顶栏之上：它必须包住整页（含 header）。只包列表的话，指示器
    // 画在容器顶端 —— 也就是顶栏下面，看起来正像"被顶栏挤下去了"。
    PullRefresh(
        // 下拉是重测延迟：测速的过程中指示器一直转，转完就是当前这一片的真实延迟。
        isRefreshing = state.section?.testing != null,
        onRefresh = actions.refresh,
        modifier = modifier.fillMaxSize(),
    ) {
        ProxyPage(state = state, actions = actions)
    }
}

/** 页面本体：骨架 + 顶栏 / 规则栏 + 四种状态。抽出来只是让外面那层刷新容器不掺进布局。 */
@Composable
private fun ProxyPage(
    state: ProxyUiState,
    actions: ProxyActions,
) {
    val section = state.section

    // 地图上的点就是这一片节点：名字认得出地区的才摆（见 mapMarkersOf）。
    val markers = remember(section?.nodes, state.stripNodePrefix) {
        mapMarkersOf(section?.nodes.orEmpty(), state.stripNodePrefix)
    }

    BaseScreenLayout(
        header = {
            Column {
                ProxyTopBar(
                    title = section?.subscription?.name ?: "代理",
                    sort = state.sort,
                    onSortChange = actions.changeSort,
                    testing = section?.testing != null,
                    onTest = actions.testDelays,
                    // 没有节点时排序与测速都无处可施，图标退到不可用。
                    enabled = section?.nodes?.isNotEmpty() == true,
                )
                RuleBar(mode = state.mode, onSelect = actions.changeMode)

                // 地图放在 header 里而不是列表里：它说的是"我在哪些地区"，与"这一屏排了哪些
                // 节点"是两件事。跟着滚走之后，滚到第二十个节点就再也看不到分布了。
                if (section != null) {
                    MapCard(
                        markers = markers,
                        onSelectNode = actions.selectNode,
                        modifier = Modifier.padding(
                            start = Dimens.screenPadding,
                            end = Dimens.screenPadding,
                            top = Space.sm,
                        ),
                    )
                }
            }
        },
    ) {
        AnimatedContent(
            targetState = section,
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
        ) { current ->
            when {
                current == null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "还没有订阅",
                        hint = "先在订阅页导入配置，节点会跟着订阅出现在这里",
                    )
                }

                current.nodes.isEmpty() && current.loading -> Loading(
                    modifier = Modifier.fillMaxSize(),
                    onRetry = actions.reload,
                )

                current.nodes.isEmpty() && current.error != null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "没能读到节点",
                        hint = current.error,
                        action = {
                            Button(
                                text = "重试",
                                onClick = actions.reload,
                                style = ButtonStyle.Tonal,
                            )
                        },
                    )
                }

                // 读完了却没有节点：正常路径上仓库会把它变成一句 error，这里是兜底，
                // 免得落进"套着刷新却什么都没有"的空白。
                current.nodes.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "这个订阅还没有节点",
                        hint = "配置里没有可用的节点",
                    )
                }

                // 有节点：网格。重读由页面级的下拉刷新触发，这里不再自带一层容器。
                else -> NodeGrid(
                    section = current,
                    stripNodePrefix = state.stripNodePrefix,
                    onSelectNode = actions.selectNode,
                )
            }
        }
    }
}

/**
 * 一片节点的列表。
 *
 * 间距、左右边距、底部让位与 `BaseScreenList` 同一套 —— 这里没用它，是因为内容区要整个
 * 交给 [AnimatedContent]（切换订阅的动画得罩住整片，而不是罩住某一张卡）。
 */
@Composable
private fun NodeGrid(
    section: ProxySection,
    stripNodePrefix: Boolean,
    onSelectNode: (String) -> Unit,
) {
    // 要拿到视口高度才能给短列表补一段可滚的空白（见 rememberStretchSlop）。
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val gridState = rememberLazyGridState()
        val slop = rememberStretchSlop(gridState, maxHeight)

        LazyVerticalGrid(
            // 两列：一屏能扫到更多节点，而单张卡的两行内容在半宽里仍然放得下。
            columns = GridCells.Fixed(NodeColumns),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.screenPadding,
                end = Dimens.screenPadding,
                top = Space.xs,
                // 最后一行要能滚到悬浮底栏之上。
                bottom = LocalScreenChrome.current.bottomInset + Space.xxl,
            ),
            horizontalArrangement = Arrangement.spacedBy(Space.sm),
            verticalArrangement = Arrangement.spacedBy(Space.sm),
        ) {

            // 重读失败时节点还在（旧清单不是错的），但得说一句这次为什么没读到，
            // 否则用户拉完只能看到转圈停下、什么都没有发生。
            section.error?.let { message ->
                item(key = SectionErrorKey, span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(bottom = Space.xs),
                    )
                }
            }

            items(section.nodes, key = { it.name }) { node ->
                // 每条回调记住一份：不 remember 的话每次重组都是新 lambda，
                // NodeCard 的参数永远不相等，滚动/测速时一半的卡会白重组一遍。
                val onClick = remember(node.name, onSelectNode) {
                    { onSelectNode(node.name) }
                }
                // 前缀过滤只改"显示成什么"，不改节点身份：key 与选中判定仍用原名。
                val title = remember(node.name, stripNodePrefix) {
                    if (stripNodePrefix) node.name.withoutNodePrefix() else node.name
                }
                NodeCard(node = node, title = title, onClick = onClick)
            }

            // 卡少时补一段空白：否则列表滚不动，骨架的拉扯感收不到手势。
            if (slop > 0.dp) {
                item(key = ListSlopKey, span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(Modifier.height(slop))
                }
            }
        }
    }
}

/** 网格里那条"这次为什么没读到"的固定 key。 */
private const val SectionErrorKey = "virgo.proxy.section.error"

/** 节点网格的列数。 */
private const val NodeColumns = 2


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
    /** 点一张节点卡：切到这个节点。 */
    val selectNode: (String) -> Unit,
    /** 重读当前订阅的配置。 */
    val reload: () -> Unit,
    /** 测当前这一片节点的延迟。 */
    val testDelays: () -> Unit,
    /** 下拉刷新：有节点就重测延迟，没有就重读配置。 */
    val refresh: () -> Unit,
) {
    companion object {
        /** 什么都不发生的一份。`@Preview` 与截图用，不进生产路径。 */
        val None = ProxyActions(
            changeMode = {},
            changeSort = {},
            selectNode = {},
            reload = {},
            testDelays = {},
            refresh = {},
        )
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

/** 预览用：快 / 中 / 慢 / 没测过四种延迟，以及一张选中的卡。 */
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
