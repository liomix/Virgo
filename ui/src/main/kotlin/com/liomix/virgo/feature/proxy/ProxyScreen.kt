package com.liomix.virgo.feature.proxy

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.Loading
import com.liomix.virgo.component.ProxyTopBar
import com.liomix.virgo.data.model.ProxyNode
import com.liomix.virgo.data.model.Subscription
import com.liomix.virgo.data.repository.TestProgress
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
 * 订阅，换订阅就整片换掉（见 [AnimatedContent] 与 `ProxyViewModel`）。
 *
 * 这样也才有"排序"这件事：排序是对**一片**节点说的。多片并列时，排序到底排哪片、
 * 每片要不要一起排，都会变成要跟用户解释的规则。
 *
 * ## 四种状态，各有各的画法
 *
 * - 没有订阅：让用户先回去导入；
 * - 正在读配置且还没有节点：转圈（[Loading]，等太久自己换成重试）；
 * - 读失败了：一句原因 + 重试，别让用户对着空白猜；
 * - 有节点：列表。正在重读时只在顶上压一条细线，不清屏。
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
            when {
                section == null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "还没有订阅",
                        hint = "先在订阅页导入配置，节点会跟着订阅出现在这里",
                    )
                }

                section.nodes.isEmpty() && section.loading -> Loading(
                    modifier = Modifier.fillMaxSize(),
                    onRetry = actions.reload,
                )

                section.nodes.isEmpty() && section.error != null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = "没能读到节点",
                        hint = section.error,
                        action = {
                            Button(
                                text = "重试",
                                onClick = actions.reload,
                                style = ButtonStyle.Tonal,
                            )
                        },
                    )
                }

                else -> NodeList(
                    section = section,
                    onSelectNode = actions.selectNode,
                    onTestDelays = actions.testDelays,
                )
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
private fun NodeList(
    section: ProxySection,
    onSelectNode: (String) -> Unit,
    onTestDelays: () -> Unit,
) {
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
            item(key = SectionHeaderKey) {
                SectionHeader(section = section, onTestDelays = onTestDelays)
            }

            // 重读配置时只在顶上压一条细线：节点还在，清屏只会让人以为出错了。
            if (section.loading) {
                item(key = SectionLoadingKey) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            if (section.nodes.isEmpty()) {
                item(key = SectionEmptyKey) {
                    EmptyState(
                        title = "这个订阅还没有节点",
                        hint = section.error ?: "配置里没有可用的节点",
                    )
                }
            } else {
                items(section.nodes, key = { it.name }) { node ->
                    NodeCard(
                        node = node,
                        modifier = Modifier.animateItem(),
                        onClick = { onSelectNode(node.name) },
                    )
                }
            }

            // 卡少时补一段空白：否则列表滚不动，骨架的拉扯感收不到手势。
            if (slop > 0.dp) {
                item(key = ListSlopKey) { Spacer(Modifier.height(slop)) }
            }
        }
    }
}

/** 一片节点的抬头：订阅名 + 测速。换订阅时它和卡片一起换，用户才知道看的是谁的节点。 */
@Composable
private fun SectionHeader(section: ProxySection, onTestDelays: () -> Unit) {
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
            TestAction(testing = section.testing, onClick = onTestDelays)
        }
    }
}

/**
 * 测速：一颗只有字的动作。
 *
 * 测的时候换成进度，且不可点 —— 已经在一遍测了，再点一次不会更快。进度直接写在按钮上，
 * 而不是另开一条进度条：用户盯着的就是这一行，眼睛不用挪。
 */
@Composable
private fun TestAction(testing: TestProgress?, onClick: () -> Unit) {
    val running = testing != null
    Text(
        text = if (testing != null) "测速 ${testing.done}/${testing.total}" else "测速",
        style = MaterialTheme.typography.labelLarge,
        color = if (running) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.primary
        },
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                enabled = !running,
                onClickLabel = "测速",
                onClick = onClick,
            )
            .padding(horizontal = Space.sm, vertical = Space.xs),
    )
}

/** 列表里的三个固定 key：抬头、加载线、空状态，都不参与换位、也不进节点序列。 */
private const val SectionHeaderKey = "virgo.proxy.section"
private const val SectionLoadingKey = "virgo.proxy.section.loading"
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
    /** 点一张节点卡：切到这个节点。 */
    val selectNode: (String) -> Unit,
    /** 重读当前订阅的配置。 */
    val reload: () -> Unit,
    /** 测当前这一片节点的延迟。 */
    val testDelays: () -> Unit,
) {
    companion object {
        /** 什么都不发生的一份。`@Preview` 与截图用，不进生产路径。 */
        val None = ProxyActions(
            changeMode = {},
            changeSort = {},
            selectNode = {},
            reload = {},
            testDelays = {},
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

/** 预览用：快 / 慢 / 没测过三种延迟，以及一张选中的卡。 */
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
