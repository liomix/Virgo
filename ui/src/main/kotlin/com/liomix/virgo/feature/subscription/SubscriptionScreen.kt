package com.liomix.virgo.feature.subscription

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.designsystem.Dimens
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.feature.subscription.component.ConfigCard
import com.liomix.virgo.feature.subscription.component.ConfigPop
import com.liomix.virgo.feature.subscription.component.QRCodeScan
import com.liomix.virgo.layout.BaseScreenLayout
import com.liomix.virgo.layout.LocalScreenChrome
import com.liomix.virgo.ui.R

/**
 * 订阅页：一列可拖动的订阅卡，右下角一颗加号。
 *
 * ## 为什么用 [BaseScreenLayout] 而不是 [com.liomix.virgo.layout.BaseScreenList]
 *
 * 底部那颗按钮要浮在列表之上、还要让开悬浮底栏 —— 这是「页面级的两层」，
 * 而 `BaseScreenList` 只给一个 `LazyColumn`。骨架本身（insets、背景、底栏占位）
 * 仍然由 [BaseScreenLayout] 提供，列表的间距规则照抄它那一套。
 *
 * ## 空状态为什么居中且没有按钮
 *
 * 导入入口现在只有一个，就在右下角。空状态里再放一颗「添加订阅」，同一件事就有两个按钮，
 * 而且一颗在屏幕中央、一颗在角落 —— 用户会以为它们是两件事。所以空状态只留说明：
 * 说清楚去哪儿点，位置也回到屏幕中央（那里原本是列表的第一项）。
 */
@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onImportUrl: (String) -> Unit,
    onImportFile: (Uri) -> Unit,
    onImportQr: (String) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var popOpen by remember { mutableStateOf(false) }
    var scanning by remember { mutableStateOf(false) }

    // 文件选择器：`OpenDocument` 拿到的 uri 是持久的，重启后仍可读，
    // 比 `GetContent` 那种「只在本次进程有效」的授权更适合存下来的订阅。
    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(onImportFile) }

    // 页面自己再套一层 Box：骨架、导入弹窗、扫码是**叠在一起**的三层。
    // 直接并列在页面作用域里，它们会被当成上下排列的三块 —— 弹窗就被排到屏幕外面去了
    // （实测点加号「没反应」，其实它已经渲染，只是在可见区之外）。
    Box(modifier = modifier.fillMaxSize()) {
        BaseScreenLayout(modifier = Modifier.fillMaxSize()) {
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
                    modifier = Modifier.fillMaxSize(),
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
                        ConfigCard(
                            subscription = item,
                            // 换位之后让两张卡滑到新位置，而不是瞬移。
                            modifier = Modifier.animateItem(),
                            onMove = { direction -> onMove(index, index + direction) },
                        )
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
                onClick = { popOpen = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = Dimens.screenPadding,
                        // 悬浮底栏是外壳画的，页面从 LocalScreenChrome 读它占了多少。
                        bottom = LocalScreenChrome.current.bottomInset + Space.md,
                    ),
            )
        }

        ConfigPop(
            visible = popOpen,
            onDismiss = { popOpen = false },
            onPickFile = { filePicker.launch(arrayOf("*/*")) },
            onImportUrl = onImportUrl,
            onScan = { scanning = true },
        )

        // 扫码是一个独立窗口：会盖住底栏，所以只在需要时组合它。
        if (scanning) {
            QRCodeScan(
                onResult = { text ->
                    scanning = false
                    onImportQr(text)
                },
                onClose = { scanning = false },
            )
        }
    }
}

/**
 * 右下角的加号：圆形、只有那枚动画图标，没有文字。
 *
 * 图标只播一遍：它是入口不是演出，一直循环会把注意力从列表上拽走。
 *
 * 尺寸：56 的按钮配 24 的图形（M3 的标准比例）。图形本身靠 [AddIconZoom] 撑满那 24，
 * 所以视觉上就是 24dp —— 再大会顶到圆边，按钮读起来就变成一个实心色块了。
 * 底色用 [MaterialTheme.colorScheme.primaryContainer]、图形用 primary：
 * 与订阅卡上那枚「导入」是同一套强调色，又比实心 FAB 轻一层。
 */
@Composable
private fun AddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(AddButtonSize),
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        LottieIcon(
            rawRes = R.raw.add,
            // 不播：按钮上的图标是符号。点一下入口就重播一遍，会让人以为「刚才那下没生效」。
            playing = false,
            idleProgress = 1f,
            // 素材的画布是 36×36，图形只占中间 16.7 —— 不放大这一圈，图标里一半是空。
            zoom = AddIconZoom,
            contentDescription = "导入配置",
        )
    }
}

private val AddButtonSize = 56.dp

/**
 * `add.json` 的图形只占画布的 23.9/36（量法同 [OptionRow] 的三枚：读图层变换算末帧可见边界，
 * 含描边宽度）。按比例放大，图形才真的占满 [LottieIcon] 那 24dp。
 */
private const val AddIconZoom = 36f / 23.9f

@Preview(showBackground = true, backgroundColor = 0xFFEEEEEE)
@Composable
private fun SubscriptionScreenEmptyPreview() {
    VirgoTheme {
        SubscriptionScreen(
            state = SubscriptionUiState(),
            onImportUrl = {},
            onImportFile = {},
            onImportQr = {},
            onMove = { _, _ -> },
        )
    }
}
