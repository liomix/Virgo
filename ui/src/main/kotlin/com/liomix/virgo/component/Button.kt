package com.liomix.virgo.component

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Space

/**
 * 按钮：文字 + 可选前置图标。
 *
 * ## 为什么自己写一个
 *
 * 不是要重造 M3 那颗按钮，是为了让「按钮」这件事在项目里只有一个样子：高度、
 * 圆角、内边距、字阶、按下反馈都定死在一处，页面不再各自 `shape = MaterialTheme.shapes.small`
 * 地拼。换版式时改这一个文件，而不是去翻每个页面。
 *
 * 底座仍是 M3 的 [Surface]：它自带 `clickable` 语义、水波纹和 `LocalContentColor`，
 * 自己糊一个 `Box + clickable` 会丢掉前三样里的后两样。
 *
 * ## 图标为什么是 `ButtonIcon` 而不是一个插槽
 *
 * 插槽（`icon: @Composable () -> Unit`）最灵活，但「尺寸、对齐、染色」就散到每个调用点去了 ——
 * 谁都会传一个 24dp 的图标进来，然后这颗按钮就和别的不一样高。
 * 收成两个变体后，调用点只表达「这是哪种图标」，怎么画由这里决定：
 *
 * ```kotlin
 * Button(text = "添加订阅", onClick = ..., icon = ButtonIcon.Vector(Icons.Add))
 * Button(text = "导入", onClick = ..., icon = ButtonIcon.Animated(R.raw.add))
 * ```
 *
 * 动画图标只播一遍（`iterations = 1`）然后停在末帧：按钮里的图标是「符号」，
 * 不是「演出」，一直循环会抢走按钮本身的注意力。
 *
 * @param text 按钮文字。单行，过长会省略 —— 两颗并排时不至于互相挤成两行
 * @param onClick 点击回调
 * @param style 视觉厚度，见 [ButtonStyle]
 * @param icon 前置图标；`null` 表示纯文字
 * @param enabled 是否可点。不可点时整体降到四成浓度，而不是换一套颜色
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.Filled,
    icon: ButtonIcon? = null,
    enabled: Boolean = true,
) {
    val container = style.containerColor().let { if (enabled) it else it.copy(alpha = ButtonDefaults.DisabledAlpha) }
    val content = style.contentColor().let { if (enabled) it else it.copy(alpha = ButtonDefaults.DisabledAlpha) }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        color = container,
        contentColor = content,
        modifier = modifier.heightIn(min = ButtonDefaults.MinHeight),
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = ButtonDefaults.HorizontalPadding,
                vertical = Space.md,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                ButtonIconContent(icon)
                Spacer(Modifier.width(ButtonDefaults.IconGap))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
            )
        }
    }
}

/** 四种厚度：实心（页面的主操作）、浅底（次级操作）、纯字（弹层里的「取消」）、危险（删除）。 */
enum class ButtonStyle {
    /** 实心底 + 反色字：一屏只该有一颗。 */
    Filled,

    /** 主色的浅底：次级操作，或与主操作并排时用。 */
    Tonal,

    /** 没有底，只有字：弹层里退让用的那颗。 */
    Text,

    /**
     * 错误色的浅底 + 错误色字：删除这类不可撤销的操作。
     *
     * 不用实心红：实心只留给「用户来这里就是为了这一下」的主操作，
     * 而删除通常是面板里顺带的一个动作，抢了主按钮的风头反而更容易误点。
     */
    Danger,
}

/**
 * 按钮图标：一枚矢量图标，或一段 lottie。
 *
 * 两个变体而不是一个「任意内容」的插槽，理由见 [Button] 的注释。
 */
sealed interface ButtonIcon {
    /** 普通矢量图标，随按钮的内容色。 */
    @Immutable
    data class Vector(val image: ImageVector) : ButtonIcon

    /** lottie 动画，同样按按钮的内容色染色 —— 素材多是纯白，直接放会看不见。 */
    @Immutable
    data class Animated(@RawRes val rawRes: Int) : ButtonIcon
}

@Composable
private fun ButtonIconContent(icon: ButtonIcon) {
    when (icon) {
        is ButtonIcon.Vector -> Icon(
            imageVector = icon.image,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize),
        )

        is ButtonIcon.Animated -> LottieIcon(
            rawRes = icon.rawRes,
            size = ButtonDefaults.IconSize,
            // 播一遍停在末帧：按钮里的图标是符号，不是演出。
            iterations = 1,
        )
    }
}

@Composable
private fun ButtonStyle.containerColor(): Color = when (this) {
    ButtonStyle.Filled -> MaterialTheme.colorScheme.primary
    ButtonStyle.Tonal -> MaterialTheme.colorScheme.primaryContainer
    ButtonStyle.Text -> Color.Transparent
    ButtonStyle.Danger -> MaterialTheme.colorScheme.errorContainer
}

@Composable
private fun ButtonStyle.contentColor(): Color = when (this) {
    ButtonStyle.Filled -> MaterialTheme.colorScheme.onPrimary
    ButtonStyle.Tonal -> MaterialTheme.colorScheme.onPrimaryContainer
    ButtonStyle.Text -> MaterialTheme.colorScheme.primary
    ButtonStyle.Danger -> MaterialTheme.colorScheme.onErrorContainer
}

/** [Button] 的默认规格。 */
object ButtonDefaults {
    /** 最小高度：手指够得着的下限，按钮再小也不低于它。 */
    val MinHeight = 48.dp

    /** 左右内边距：文字与圆角之间留得住气。 */
    val HorizontalPadding = Space.xl

    /** 图标边长：比正文大一点、比标题小一点，和文字视觉重量相当。 */
    val IconSize = 18.dp

    /** 图标与文字的间距。 */
    val IconGap = Space.sm

    /** 不可点时的整体浓度。 */
    const val DisabledAlpha = 0.4f
}
