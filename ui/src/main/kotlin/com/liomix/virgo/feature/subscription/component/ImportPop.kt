package com.liomix.virgo.feature.subscription.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.BasePop
import com.liomix.virgo.component.BottomPop
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.component.InputBox
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.ui.R
import kotlinx.coroutines.delay

/**
 * 导入配置：先选一条路（居中弹层），选了链接再换成填表（底部面板）。
 *
 * ## 为什么分两层，而不是在一个弹层里换内容
 *
 * 两者的体量差得太多。三个入口是「选一条」——轻、短、居中一眼看完；填地址要键盘、
 * 要滚动、要能拖走，是底部面板的活。硬塞进同一个小框里，第二步会被键盘顶出屏幕。
 *
 * 分层的代价是交接：关掉一个再升起另一个，中间那一瞬两个遮罩会叠在一起，画面会
 * 突然暗一下。所以第二步不是立刻打开，而是等第一步的遮罩淡完（[HandoffMs]）。
 * 这一步的等待是看得见的顺序，不是卡顿。
 *
 * ## 为什么表单不叠在入口之上
 *
 * 叠着的话用户要记「我在第几层、返回会退到哪」。换成两个并列的层之后，每一层都只有
 * 一个「返回」：底部面板往下拖就回到列表，不需要先退回入口再退一次。
 *
 * @param onPickFile 交给系统文件选择器
 * @param onImportUrl 表单已确认：地址、名称（可空）、UA（可空）
 * @param onScan 打开扫码
 */
@Composable
fun ImportPop(
    visible: Boolean,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onImportUrl: (url: String, name: String?, userAgent: String?) -> Unit,
    onScan: () -> Unit,
) {
    var stage by remember { mutableStateOf(Stage.Closed) }
    var formOpen by remember { mutableStateOf(false) }

    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }

    LaunchedEffect(visible) {
        if (visible) {
            stage = Stage.Choosing
        } else {
            stage = Stage.Closed
            formOpen = false
        }
    }

    // 交接：入口那层的遮罩淡完再升面板，避免两片半透明黑叠加成一次「变暗」。
    LaunchedEffect(stage) {
        if (stage == Stage.Form) {
            delay(HandoffMs)
            formOpen = true
        }
    }

    // 收起面板就清空：下次打开是从头填，而不是接着上次那半条地址。
    LaunchedEffect(formOpen) {
        if (!formOpen) {
            url = ""
            name = ""
            userAgent = ""
        }
    }

    BasePop(
        visible = visible && stage == Stage.Choosing,
        onDismiss = onDismiss,
    ) {
        ChooseStep(
            onPickFile = {
                onDismiss()
                onPickFile()
            },
            onImportLink = { stage = Stage.Form },
            onScan = {
                onDismiss()
                onScan()
            },
        )
    }

    BottomPop(expanded = formOpen, onDismissRequest = onDismiss) {
        FormStep(
            url = url,
            onUrlChange = { url = it },
            name = name,
            onNameChange = { name = it },
            userAgent = userAgent,
            onUserAgentChange = { userAgent = it },
            onCancel = onDismiss,
            onSubmit = {
                val address = url.trim()
                if (address.isNotEmpty()) {
                    onDismiss()
                    onImportUrl(
                        address,
                        name.trim().takeIf { it.isNotEmpty() },
                        userAgent.trim().takeIf { it.isNotEmpty() },
                    )
                }
            },
        )
    }
}

@Composable
private fun ChooseStep(
    onPickFile: () -> Unit,
    onImportLink: () -> Unit,
    onScan: () -> Unit,
) {
    Text(
        text = "导入配置",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(Space.md))
    Column(verticalArrangement = Arrangement.spacedBy(Space.xxs)) {
        OptionRow(
            icon = R.raw.import_folder,
            iconSize = FolderIconSize,
            iconZoom = FolderZoom,
            title = "从文件导入",
            subtitle = "选一个本地的配置文件",
            onClick = onPickFile,
        )
        OptionRow(
            icon = R.raw.import_link,
            iconSize = LinkIconSize,
            iconZoom = LinkZoom,
            title = "从链接导入",
            subtitle = "粘贴订阅地址，可填名称与 UA",
            onClick = onImportLink,
        )
        OptionRow(
            icon = R.raw.import_qrcode,
            iconSize = QrIconSize,
            iconZoom = QrZoom,
            title = "扫二维码导入",
            subtitle = "订阅地址通常就在二维码里",
            onClick = onScan,
        )
    }
}

/**
 * 表单：地址、名称、UA。
 *
 * 面板高度随内容走，键盘弹起时 `BottomPop` 会把内容顶上去；这里只要保证
 * 内容比一屏高时能滚（三个字段 + 按钮在窄屏横屏下会超）。
 */
@Composable
private fun ColumnScope.FormStep(
    url: String,
    onUrlChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    userAgent: String,
    onUserAgentChange: (String) -> Unit,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xl)
            .padding(bottom = Space.xxl),
    ) {
        Text(
            text = "从链接导入",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(Space.md))

        InputBox(
            value = url,
            onValueChange = onUrlChange,
            label = "订阅地址",
            placeholder = "https://…",
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(Space.md))
        InputBox(
            value = name,
            onValueChange = onNameChange,
            label = "名称（可选）",
        )
        Spacer(Modifier.height(Space.md))
        InputBox(
            value = userAgent,
            onValueChange = onUserAgentChange,
            label = "User-Agent（可选）",
        )

        Spacer(Modifier.height(Space.lg))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(text = "取消", onClick = onCancel, style = ButtonStyle.Text)
            Spacer(Modifier.width(Space.xs))
            Button(text = "导入", onClick = onSubmit, enabled = url.isNotBlank())
        }
    }
}

/**
 * 一个入口：动画图标 + 标题 + 一句补充 + 右箭头。
 *
 * 尺寸与 [LottieIcon] 的 `zoom` 是两件事：`zoom` 补的是**画布留白**（同一条素材自己
 * 比画布小一圈），`iconSize` 补的是**图形之间的视觉重量**。三枚素材的图形分别是
 * 一张宽扁的文件夹、一个近乎实心的方框、一个点阵方块 —— 塞进同样大小的框里，
 * 文件夹会明显偏小、链接偏大，因为眼睛量的是墨迹面积而不是包围盒。
 */
@Composable
private fun OptionRow(
    @androidx.annotation.RawRes icon: Int,
    iconSize: Dp,
    iconZoom: Float,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Space.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LottieIcon(
            rawRes = icon,
            size = iconSize,
            zoom = iconZoom,
            tint = MaterialTheme.colorScheme.primary,
            contentDescription = null,
        )
        Spacer(Modifier.width(Space.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// 三枚素材的图形各自占画布多少：读 json 的图层变换，逐帧算可见边界（含描边宽度），
// 取**末帧** —— 播完停住的那一帧才是用户一直看着的那张图。分母是画布长边，
// 因为 ContentScale.Fit 把长边装进 size，长边正好等于 size。
//
// 量出来的占比差得很远（82.5% / 36% / 41%）：素材来自不同作者，留白各自一套，
// 靠 size 统一不了。放大 1/占比，三枚才都填满各自的框。
private const val FolderZoom = 400f / 330f // 画布 400×350，末帧图形 330×171
private const val LinkZoom = 90f / 32.8f // 画布 90×90，末帧图形 32.4×32.8
private const val QrZoom = 234f / 96f // 画布 234×234，末帧图形 96×90

/**
 * 三个框的边长：填满之后各自的**视觉重量**还要再校一次。
 *
 * 二维码那枚是基准（24dp）：点阵的疏密与 24dp 的常用图标一致。
 * 文件夹的图形是 330×171 的宽条，填满 24dp 的框之后高度只剩 12.4dp —— 与旁边的方块比
 * 会显得小一号，所以框给到 30dp（高度 15.5dp，宽度 30dp）。
 * 链接那枚在 24dp 时是一整块实心方框，墨迹比点阵重得多，缩到 21dp 才和二维码同重。
 */
private val FolderIconSize = 30.dp
private val LinkIconSize = 21.dp
private val QrIconSize = 24.dp

/**
 * 关掉入口、升起面板之间留的空档。
 *
 * 取 `Motion.Fast`（120ms）再宽裕一点：那正是入口那层遮罩淡完的时间，早一帧打开就会
 * 看到两片黑叠在一起，晚太多又显得卡。
 */
private const val HandoffMs = Motion.Fast + 60L

/** 导入流程停在哪一步。 */
private enum class Stage { Closed, Choosing, Form }
