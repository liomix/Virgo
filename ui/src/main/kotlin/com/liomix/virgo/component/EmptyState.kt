package com.liomix.virgo.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.ui.R

/**
 * 空状态：动画插画 + 标题 + 提示 + 可选操作。
 *
 * 插画用 lottie 而不是矢量图标：空状态是用户**停留**的页面（列表还没数据、配置还没导入），
 * 一张会呼吸的图能把这半秒的等待变得可接受；换成静态图标，留白就只是留白。
 *
 * 素材自带配色（13 种填充色），所以 `themed = false` 保留原色 —— 一旦染色，
 * 深浅两种主题里都会糊成一块单色块，插画的意义就没了。
 *
 * @param title 一句话说明「现在没有东西」，不要写「暂无数据」
 * @param hint 补充「怎么才会有」，可为空
 * @param action 可选操作按钮（导入配置、开始检测）
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Space.xxl, vertical = Space.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LottieIcon(
            rawRes = R.raw.empty_state,
            size = EmptyStateDefaults.IllustrationSize,
            themed = false,
            // 插画是「会呼吸的一张图」，与图标不同，它该一直动。
            iterations = LottieConstants.IterateForever,
            contentDescription = null,
        )
        Spacer(Modifier.height(Space.lg))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        if (hint != null) {
            Spacer(Modifier.height(Space.xs))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (action != null) {
            Spacer(Modifier.height(Space.lg))
            action()
        }
    }
}

/** [EmptyState] 的默认规格。 */
object EmptyStateDefaults {
    /** 插画边长：小到不喧宾夺主，大到能撑住一整屏的空白。 */
    val IllustrationSize: Dp = 132.dp
}
