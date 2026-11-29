package com.liomix.virgo.feature.subscription.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import com.liomix.virgo.component.BasePop
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.component.LottieIcon
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.ui.R

/**
 * 导入配置的弹窗：三个入口，选了 URL 之后在原地换成输入框。
 *
 * ## 为什么输入框不另开一层
 *
 * 「填地址」是「选 URL 导入」的下一步，不是另一件事。再叠一个弹窗，用户就得记
 * 「我是在第二个框里，返回会退到哪一层」。换内容而不是叠层，返回一次就回到列表 ——
 * 与 [com.liomix.virgo.component.BasePop] 的遮罩、返回键也天然一致。
 *
 * 每次关闭都会清空输入：下次打开是从头选，而不是接着上次那半条地址。
 *
 * @param onPickFile 交给系统文件选择器
 * @param onImportUrl 地址已确认，交给服务层
 * @param onScan 打开扫码
 */
@Composable
fun ConfigPop(
    visible: Boolean,
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onImportUrl: (String) -> Unit,
    onScan: () -> Unit,
) {
    var step by remember { mutableStateOf(Step.Choose) }
    var url by remember { mutableStateOf("") }

    // 关掉就回到第一步：下次打开看到的是「从哪导入」，而不是上次留下的输入框。
    LaunchedEffect(visible) {
        if (!visible) {
            step = Step.Choose
            url = ""
        }
    }

    BasePop(visible = visible, onDismiss = onDismiss) {
        when (step) {
            Step.Choose -> {
                Text(
                    text = "导入配置",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Space.md))
                Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                    OptionRow(
                        icon = R.raw.import_folder,
                        iconZoom = FolderZoom,
                        title = "从文件导入",
                        subtitle = "选一个本地的配置文件",
                        onClick = {
                            onDismiss()
                            onPickFile()
                        },
                    )
                    OptionRow(
                        icon = R.raw.import_link,
                        iconZoom = LinkZoom,
                        title = "从链接导入",
                        subtitle = "粘贴订阅地址",
                        onClick = { step = Step.Url },
                    )
                    OptionRow(
                        icon = R.raw.import_qrcode,
                        iconZoom = QrZoom,
                        title = "扫二维码导入",
                        subtitle = "订阅地址通常就在二维码里",
                        onClick = {
                            onDismiss()
                            onScan()
                        },
                    )
                }
            }

            Step.Url -> {
                Text(
                    text = "订阅地址",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(Space.md))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("https://…") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                )
                Spacer(Modifier.height(Space.lg))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        text = "返回",
                        onClick = { step = Step.Choose },
                        style = ButtonStyle.Text,
                    )
                    Spacer(Modifier.width(Space.xs))
                    Button(
                        text = "导入",
                        onClick = {
                            val address = url.trim()
                            if (address.isNotEmpty()) {
                                onDismiss()
                                onImportUrl(address)
                            }
                        },
                        enabled = url.isNotBlank(),
                    )
                }
            }
        }
    }
}

/**
 * 一个入口：动画图标 + 标题 + 一句补充 + 右箭头。
 *
 * 图标尺寸不传，用 [LottieIcon] 的默认 24dp；三枚素材的留白各不相同，
 * 靠 [OptionRow] 的 `iconZoom` 把它们拉到同一条视觉基线上（见下面三个常数的量法）。
 */
@Composable
private fun OptionRow(
    @androidx.annotation.RawRes icon: Int,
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

// 三个素材的图形各自占画布多少：读 json 的图层变换，逐帧算可见边界（含描边宽度），
// 取**末帧** —— 播完停住的那一帧才是用户一直看着的那张图。分母是画布长边，
// 因为 ContentScale.Fit 把长边装进 size，长边正好等于 size。
//
// 量出来的占比差得很远（82.5% / 36% / 41%）：素材来自不同作者，留白各自一套，
// 靠 size 统一不了。放大 1/占比，三枚在屏幕上才都是 24dp 那么大一—
private const val FolderZoom = 400f / 330f // 画布 400×350，末帧图形 330×171
private const val LinkZoom = 90f / 32.8f // 画布 90×90，末帧图形 32.4×32.8
private const val QrZoom = 234f / 96f // 画布 234×234，末帧图形 96×90

/** 弹窗当前停在哪一步。 */
private enum class Step { Choose, Url }
