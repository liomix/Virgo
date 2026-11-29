package com.liomix.virgo.feature.subscription.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.component.InputBox
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.ui.R

/**
 * 导入配置的居中弹层：三个入口，选了链接之后在原地换成表单。
 *
 * ## 为什么导入走 [BasePop]，编辑走 `BottomPop`
 *
 * 导入是「选一条路」——三个选项、一眼看完、选完就走，居中正好；编辑是「填一张表」——
 * 四个字段、要看上下文、随时想收起键盘，底部面板才放得下。
 * 两种浮层不是二选一，是各管各的一端。
 *
 * ## 为什么表单不另开一层
 *
 * 「填地址」是「从链接导入」的下一步，不是另一件事。再叠一层，用户就得记
 * 「我是在第二层，返回会退到哪」。换内容而不是叠层，返回一次就回到列表。
 *
 * 每次关闭都会清空输入：下次打开是从头选，而不是接着上次那半条地址。
 *
 * @param onPickFile 交给系统文件选择器
 * @param onImportUrl 表单已确认：地址、名称（可空）、自动更新间隔（小时，0 = 从不）、UA（可空）
 * @param onScan 打开扫码
 */
@Composable
fun ImportPop(
    visible: Boolean,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onImportUrl: (url: String, name: String?, autoUpdateHours: Int, userAgent: String?) -> Unit,
    onScan: () -> Unit,
) {
    var step by remember { mutableStateOf(Step.Choose) }
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var autoUpdateHours by remember { mutableStateOf("") }
    var userAgent by remember { mutableStateOf("") }

    // 关掉就回到第一步：下次打开看到的是「从哪导入」，而不是上次留下的输入框。
    LaunchedEffect(visible) {
        if (!visible) {
            step = Step.Choose
            url = ""
            name = ""
            autoUpdateHours = ""
            userAgent = ""
        }
    }

    BasePop(visible = visible, onDismiss = onDismiss) {
        when (step) {
            Step.Choose -> ChooseStep(
                onPickFile = {
                    onDismiss()
                    onPickFile()
                },
                onImportLink = { step = Step.Form },
                onScan = {
                    onDismiss()
                    onScan()
                },
            )

            Step.Form -> FormStep(
                url = url,
                onUrlChange = { url = it },
                name = name,
                onNameChange = { name = it },
                autoUpdateHours = autoUpdateHours,
                onAutoUpdateChange = { autoUpdateHours = it },
                userAgent = userAgent,
                onUserAgentChange = { userAgent = it },
                onBack = { step = Step.Choose },
                onSubmit = {
                    val address = url.trim()
                    if (address.isNotEmpty()) {
                        onDismiss()
                        onImportUrl(
                            address,
                            name.trim().takeIf { it.isNotEmpty() },
                            autoUpdateHours.toHours(),
                            userAgent.trim().takeIf { it.isNotEmpty() },
                        )
                    }
                },
            )
        }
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
            subtitle = "粘贴订阅地址，可配置名称与自动更新",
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
 * 表单：地址、名称、自动更新的间隔、UA。
 *
 * 四行字段比面板高时会滚动（键盘弹起时尤其）—— 标题与按钮留在原处，只有字段那一列滚，
 * 用户不会滚着滚着把「导入」滚没了。
 */
@Composable
private fun FormStep(
    url: String,
    onUrlChange: (String) -> Unit,
    name: String,
    onNameChange: (String) -> Unit,
    autoUpdateHours: String,
    onAutoUpdateChange: (String) -> Unit,
    userAgent: String,
    onUserAgentChange: (String) -> Unit,
    onBack: () -> Unit,
    onSubmit: () -> Unit,
) {
    Text(
        text = "从链接导入",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(Space.md))

    Column(
        modifier = Modifier
            .heightIn(max = FormMaxHeight)
            .verticalScroll(rememberScrollState()),
    ) {
        InputBox(
            value = url,
            onValueChange = onUrlChange,
            label = "订阅地址",
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Spacer(Modifier.height(Space.md))
        InputBox(
            value = name,
            onValueChange = onNameChange,
            label = "名称（可选）",
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Spacer(Modifier.height(Space.md))
        InputBox(
            value = autoUpdateHours,
            // 只收数字：这个字段存的是小时数，字母进来没法解释，也没法保存。
            onValueChange = { input -> onAutoUpdateChange(input.filter { it.isDigit() }) },
            label = "自动更新间隔",
            suffix = "小时",
            keyboardType = KeyboardType.Number,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
        Spacer(Modifier.height(Space.xs))
        Text(
            text = "留空或 0 表示不自动更新 · 可填任意小时数",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Space.md))
        InputBox(
            value = userAgent,
            onValueChange = onUserAgentChange,
            label = "User-Agent（可选）",
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }

    Spacer(Modifier.height(Space.lg))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        Button(text = "返回", onClick = onBack, style = ButtonStyle.Text)
        Spacer(Modifier.width(Space.xs))
        Button(text = "导入", onClick = onSubmit, enabled = url.isNotBlank())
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

/** 间隔输入框里的文字 → 小时数。空、非数字、负数都落回 0（= 从不）。 */
internal fun String.toHours(): Int = trim().toIntOrNull()?.coerceIn(0, MaxAutoUpdateHours) ?: 0

/** 与 `SubscriptionRepository` 的上限一致：一周。更长的间隔没有哪家机场这么发。 */
internal const val MaxAutoUpdateHours = 24 * 7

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

/** 字段那一列的最高高度：再高就让它在里面滚，别把面板顶出屏幕。 */
private val FormMaxHeight = 320.dp

/** 弹层当前停在哪一步。 */
private enum class Step { Choose, Form }
