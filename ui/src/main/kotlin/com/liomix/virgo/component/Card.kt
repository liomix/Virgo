package com.liomix.virgo.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space

/**
 * 所有卡片的唯一入口。
 *
 * 禁止在页面里直接 `Surface + padding` 手搓卡片 —— 圆角、底色、内边距、玻璃的边缘
 * 一旦分叉，主题换色就会半新半旧。
 *
 * ## 为什么是玻璃而不是实底
 *
 * 卡片的浓度是可调的（设置 → 主题 → 透明度），所以它必须是一层「透」的填充，
 * 而不是一块刷死的 `Surface`。透出来的就是页面底色下的那点差额 —— 页面底色本身是平的，
 * 所以这里不铺模糊（[GlassStyle] 里写过：没有可糊的东西时，模糊只是白烧一次离屏）。
 *
 * 边缘那一圈是这套玻璃在页面底色上唯一的边界交代：卡片越透，它越重要。
 *
 * 底色取 `surfaceContainerHigh` 而不是更浅的 `surfaceContainerLow`：卡片与页面底色
 * 本来只差一个明度台阶，取最浅那档再乘 60% 的不透明度，差值小到调滑块也看不出变化 ——
 * 控件就在那儿，拖了却没反应。深一档，浓度才有可调的空间。
 *
 * @param containerAlpha 底色浓度（1 = 实心）。默认跟随外观设置里的「卡片浓度」；
 *   只有一个地方要覆盖它：**拖动中被举起来的那张副本**。它压在别的卡片上方，
 *   半透明会与下面的卡叠成一块更亮的条 —— 那正是「拖着拖着出现一条白带」的来源。
 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    containerAlpha: Float = LocalAppearance.current.appearance.cardAlpha,
    contentPadding: PaddingValues = PaddingValues(Space.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 圆角取 `medium`（16dp）：卡片矮（两行内容），22dp 在这么小的方框上显得"鼓"，
    // 像被吹胀的胶囊；16dp 才读成一张有厚度的卡。
    val shape = MaterialTheme.shapes.medium
    val style = GlassStyle(
        fill = containerColor.copy(alpha = containerAlpha),
        edge = MaterialTheme.colorScheme.outlineVariant.copy(alpha = CardEdgeAlpha),
    )

    // 内容色跟着底色的语义走（深色卡片上给浅字），与 `Surface` 的行为一致 ——
    // 少了这一层，卡片里没写 colour 的 Text 会掉回默认的黑色。
    CompositionLocalProvider(LocalContentColor provides contentColorFor(containerColor)) {
        Column(
            modifier = modifier
                .glass(style = style, shape = shape)
                // 点按在裁剪之后接：涟漪落在圆角内，四个角点不到。
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(contentPadding),
            content = content,
        )
    }
}

/** 卡片边缘的浓度：够交代边界，又不至于让一屏卡片看起来都描了框。 */
private const val CardEdgeAlpha = 0.5f
