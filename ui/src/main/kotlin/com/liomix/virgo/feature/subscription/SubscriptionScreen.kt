package com.liomix.virgo.feature.subscription

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.component.PullRefresh
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.subscription.component.ConfigCard
import com.liomix.virgo.feature.subscription.component.ConfigEditPop
import com.liomix.virgo.feature.subscription.component.ImportPop
import com.liomix.virgo.feature.subscription.component.QRCodeScan
import com.liomix.virgo.feature.subscription.data.Subscription
import com.liomix.virgo.layout.BaseScreenLayout
import com.liomix.virgo.layout.ListSlopKey
import com.liomix.virgo.layout.LocalScreenChrome
import com.liomix.virgo.layout.rememberStretchSlop
import com.liomix.virgo.ui.R
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * 订阅页：一列可拖动的订阅卡，右下角一颗加号。
 *
 * ## 三种浮层各管一件事
 *
 * - 点加号 → [ImportPop]：居中的弹层，选一条导入的路（轻、短、一次看完）。
 * - 点卡片 → [ConfigEditPop]：底部面板，改这一条的配置（要填表、要滚、要收起键盘）。
 * - 长按拖动 → 直接在列表里换位，不开任何浮层。
 *
 * ## 为什么用 [BaseScreenLayout] 而不是 [com.liomix.virgo.layout.BaseScreenList]
 *
 * 底部那颗按钮要浮在列表之上、还要让开悬浮底栏 —— 这是「页面级的两层」，
 * 而 `BaseScreenList` 只给一个 `LazyColumn`。骨架本身（insets、背景、底栏占位）
 * 仍然由 [BaseScreenLayout] 提供，列表的间距规则照抄它那一套。
 *
 * ## 拖动时那张卡为什么不留在列表里
 *
 * `LazyColumn` 的绘制顺序就是 item 顺序，`zIndex` 在列表里不生效：被拖的卡一旦越过
 * 邻居，就会被邻居盖住半个。所以这里把「正在拖的那张」画到页面根部的浮层里
 * （[DragGhost]），列表里那格只留一个透明的空档占位。浮层在列表之后绘制，天然压住一切。
 */
@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    actions: SubscriptionActions,
    modifier: Modifier = Modifier,
) {
    var importOpen by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }
    var pendingPick by remember { mutableStateOf(false) }
    var addTaps by remember { mutableIntStateOf(0) }
    // 非 null = 底部编辑面板开着，值是正在编的那条。
    var editing by remember { mutableStateOf<Subscription?>(null) }

    val listState = rememberLazyListState()
    // 两个坐标原点：列表在窗口里的上沿、页面在窗口里的上沿。落位只用前者算，
    // 用后者把浮层摆回页面坐标 —— 少了这一步，浮层会整体偏掉一个状态栏的高度。
    var listTop by remember { mutableFloatStateOf(0f) }
    var pageTop by remember { mutableFloatStateOf(0f) }
    // 拖动状态分两层读：浮层每帧都要 `dy`，列表只关心「哪一张在被拖」。
    // 直接让列表去读整个状态的话，手指每移动一像素，可见的几张卡都要重组一次。
    val dragState = remember { mutableStateOf<DragState?>(null) }
    val draggedId = remember { derivedStateOf { dragState.value?.id } }

    // 文件选择器：`OpenDocument` 拿到的 uri 是持久的，重启后仍可读，
    // 比 `GetContent` 那种「只在本次进程有效」的授权更适合存下来的订阅。
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(actions.importFile) }

    // 面板先滑走，再拉系统选择器。反过来的话，选择器一盖上来就把面板的收尾截断了，
    // 看起来像「点了那一下之后什么都没发生」。
    LaunchedEffect(pendingPick) {
        if (pendingPick) {
            delay(PickDelayMs)
            filePicker.launch(arrayOf("*/*"))
            pendingPick = false
        }
    }

    /**
     * 累计位移、算落点、必要时立刻换位。
     *
     * 位移不清零：浮层的位置只由「按下时的位置 + 总位移」决定。之前每换一次位就归零，
     * 归零那一帧卡片会瞬移回原位，看着像闪了一下。
     */
    fun trackDrag(deltaY: Float) {
        val current = dragState.value ?: return
        val dy = current.dy + deltaY
        val center = current.top + current.height / 2f + dy
        val target = listState.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            // 尾部那段占位不是卡片，算进来会让换位落点整体偏一格。
            item.key != current.id &&
                item.key != ListSlopKey &&
                center >= listTop + item.offset &&
                center <= listTop + item.offset + item.size
        }?.index

        dragState.value = if (target != null && target != current.index) {
            actions.move(current.index, target)
            current.copy(index = target, dy = dy)
        } else {
            current.copy(dy = dy)
        }
    }

    // 页面自己再套一层 Box：骨架、拖动浮层、两种面板、扫码是**叠在一起**的几层。
    // 直接并列在页面作用域里，它们会被当成上下排列的几块 —— 面板就被排到屏幕外面去了。
    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { pageTop = it.positionInRoot().y },
    ) {
        BaseScreenLayout(modifier = Modifier.fillMaxSize()) {
            // 要拿到视口高度才能给短列表补一段可滚的空白（见 rememberStretchSlop）。
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slop = rememberStretchSlop(listState, maxHeight)

                // 刷新是组件：只包住「用来拉数据的那块内容」，不包 FAB 与顶上的进度线 ——
                // 按钮不该跟着内容一起被拽长。
                PullRefresh(
                    isRefreshing = state.refreshingAll,
                    onRefresh = actions.refreshAll,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (state.items.isEmpty()) {
                        EmptyState(
                            title = "还没有订阅",
                            hint = "点右下角的加号，从文件、链接或二维码导入",
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = Space.xxxl),
                        )
                    } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .onGloballyPositioned { listTop = it.positionInRoot().y },
                        // 与 BaseScreenList 同一套间距：左右页面边距，底部让出底栏。
                        contentPadding = PaddingValues(
                            start = Dimens.screenPadding,
                            end = Dimens.screenPadding,
                            top = Space.sm,
                            bottom = LocalScreenChrome.current.bottomInset + Space.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(Space.sm),
                    ) {
                        itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
                            val beingDragged = draggedId.value == item.id
                            ConfigCard(
                                subscription = item,
                                // 被拖的那张留空档：高度还在，列表不会跳；内容交给浮层画。
                                modifier = Modifier
                                    .animateItem()
                                    .alpha(if (beingDragged) 0f else 1f),
                                onClick = { editing = item },
                                refreshing = item.id in state.refreshing,
                                // 本地文件没有服务端可问，就不给刷新按钮 —— 一个按下去只会
                                // 弹「没有服务端可更新」的按钮，不如不画。
                                onRefresh = if (item.source == Subscription.Source.File) {
                                    null
                                } else {
                                    { actions.refresh(item.id) }
                                },
                                onDragStart = { top, height ->
                                    dragState.value = DragState(
                                        id = item.id,
                                        index = index,
                                        top = top,
                                        height = height,
                                    )
                                },
                                onDrag = ::trackDrag,
                                onDragEnd = { dragState.value = null },
                            )
                        }
                        // 卡少时补一段空白：否则列表滚不动，骨架的拉扯感收不到手势。
                        if (slop > 0.dp) {
                            item(key = ListSlopKey) { Spacer(Modifier.height(slop)) }
                        }
                    }
                }
            }

            // 导入要联网拉一次用量，可能持续几秒；只在顶上给一条细线，不挡操作。
            if (state.importing) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                )
            }

            AddButton(
                onClick = {
                    addTaps++
                    importOpen = true
                },
                pulse = addTaps,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = Dimens.screenPadding,
                        // 悬浮底栏是外壳画的，页面从 LocalScreenChrome 读它占了多少。
                        bottom = LocalScreenChrome.current.bottomInset + Space.md,
                    ),
            )
            }
        }

        // 浮层画在骨架之后：它要压住列表里的每一张卡，也包括正被拖着的那张旁边的邻居。
        DragGhost(dragState = dragState, state = state, pageTop = pageTop)

        ImportPop(
            visible = importOpen,
            onDismiss = { importOpen = false },
            onPickFile = {
                importOpen = false
                pendingPick = true
            },
            onImportUrl = actions.importUrl,
            onScan = {
                importOpen = false
                scanning = true
            },
        )

        ConfigEditPop(
            subscription = editing,
            onDismiss = { editing = null },
            onSave = { id, name, url, ua -> actions.save(id, name, url, ua) },
            onDelete = actions.delete,
            onRefresh = actions.refresh,
        )

        // 扫码是一个独立窗口：会盖住底栏，所以只在需要时组合它。
        if (scanning) {
            QRCodeScan(
                onResult = { text ->
                    scanning = false
                    actions.importQr(text)
                },
                onClose = { scanning = false },
            )
        }
    }
}

/** 被拖的那张卡在窗口里的起点与总位移。 */
private data class DragState(
    val id: String,
    val index: Int,
    /** 按下时卡片上沿在窗口里的 y（px）。 */
    val top: Float,
    /** 卡片高度（px）。 */
    val height: Float,
    /** 自按下以来的累计位移（px），向下为正。 */
    val dy: Float = 0f,
)

/**
 * 拖动中的卡片副本：跟手、放大一点、带投影。
 *
 * 它没有手势 —— 手势在列表里那张透明的原卡上（手指按住的就是它）。
 * 副本只负责「看起来被拿在手里」。
 */
@Composable
private fun DragGhost(
    dragState: MutableState<DragState?>,
    state: SubscriptionUiState,
    pageTop: Float,
) {
    // 这个读取发生在浮层自己的作用域里：每帧只重组这一张副本，列表一动不动。
    val current = dragState.value ?: return
    val dragged = state.items.firstOrNull { it.id == current.id } ?: return
    // 与弹层同一档阴影：三成浓度的黑，只在边缘留一圈「离开页面」的暗示。
    val ghostShadowColor = MaterialTheme.colorScheme.scrim.copy(alpha = GhostShadowAlpha)

    ConfigCard(
        subscription = dragged,
        draggable = false,
        // 副本必须不透明：它压在别的卡片上方，半透明会与下面的卡叠成一条更亮的带子。
        containerAlpha = 1f,
        modifier = Modifier
            .offset { IntOffset(0, (current.top - pageTop + current.dy).roundToInt()) }
            .fillMaxWidth()
            .padding(horizontal = Dimens.screenPadding)
            // 阴影跟着弹层那一档走：柔和、不糊黑边。
            .shadow(
                elevation = GhostElevation,
                shape = MaterialTheme.shapes.large,
                clip = false,
                ambientColor = ghostShadowColor,
                spotColor = ghostShadowColor,
            )
            .graphicsLayer {
                scaleX = GhostScale
                scaleY = GhostScale
            },
    )
}

/**
 * 右下角的加号：圆形、只有那枚动画图标，没有文字。
 *
 * 点的时候让图标**播一遍**：这是唯一一处「按下去有回应」的地方 —— 面板升起要等一帧，
 * 期间只看得到一个静止的加号，会让人怀疑是不是没点上。播完停在末帧，与静态图标同一张图。
 */
@Composable
private fun AddButton(
    onClick: () -> Unit,
    pulse: Int,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(AddButtonSize),
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        // key 换了就重建一次：lottie 的进度是 remember 的，不换 key 不会重播。
        key(pulse) {
            LottieIcon(
                rawRes = R.raw.add,
                size = AddIconSize,
                // 素材的画布是 36×36，图形只占中间 16.7 —— 不放大这一圈，图标里一半是空。
                zoom = AddIconZoom,
                playing = pulse > 0,
                idleProgress = 1f,
                contentDescription = "导入配置",
            )
        }
    }
}

private val AddButtonSize = 56.dp
private val AddIconSize = Dimens.iconSize

/**
 * `add.json` 的图形只占画布的 133/200（实测：画进 200×200 位图后扫非透明像素，取播放末帧），
 * 按比例放大，图形才真的占满 [AddIconSize]。
 */
private const val AddIconZoom = 200f / 133f

/** 拖动中的副本放大一点：卡从列表里「拿起来」了。 */
private const val GhostScale = 1.02f

/** 副本的投影：比卡片本身高，才读成「浮在别的卡上面」。 */
private val GhostElevation = 10.dp

/** 与 `PopDefaults.ShadowAlpha` 同一档浓度。 */
private const val GhostShadowAlpha = 0.3f

/** 面板滑走再拉选择器的间隔。约等于一次 [com.liomix.virgo.designsystem.Motion.Medium]。 */
private const val PickDelayMs = 220L

@Preview(showBackground = true, backgroundColor = 0xFFEEEEEE)
@Composable
private fun SubscriptionScreenEmptyPreview() {
    VirgoTheme {
        SubscriptionScreen(
            state = SubscriptionUiState(),
            actions = SubscriptionActions.None,
        )
    }
}

/**
 * 订阅页能对数据做的事，收成一份。
 *
 * 页面不认识 ViewModel —— 它只需要「点这里会发生什么」。这也让 `@Preview` 不必造一个
 * 带 `Application` 的 ViewModel，全填空实现就能看版式。
 *
 * 实例由接线层 `remember` 住：里面装的是方法引用，每次重组新建一份，
 * 页面里拿它当 key 的手势与 effect 都会跟着重启。
 */
@Immutable
data class SubscriptionActions(
    val importUrl: (url: String, name: String?, userAgent: String?) -> Unit,
    val importFile: (Uri) -> Unit,
    val importQr: (text: String) -> Unit,
    val move: (from: Int, to: Int) -> Unit,
    val save: (id: String, name: String, url: String, userAgent: String?) -> Unit,
    val delete: (id: String) -> Unit,
    val refresh: (id: String) -> Unit,
    /** 下拉刷新全部：把每一条远程订阅都问一遍。 */
    val refreshAll: () -> Unit,
) {
    companion object {
        /** 什么都没有发生的一份。`@Preview` 与截图用，不进生产路径。 */
        val None = SubscriptionActions(
            importUrl = { _, _, _ -> },
            importFile = {},
            importQr = {},
            move = { _, _ -> },
            save = { _, _, _, _ -> },
            delete = {},
            refresh = {},
            refreshAll = {},
        )
    }
}
