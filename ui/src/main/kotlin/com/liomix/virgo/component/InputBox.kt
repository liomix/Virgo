package com.liomix.virgo.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

/**
 * 输入框：一条描边的圆角框 + 一个会浮起来的标签。
 *
 * ## 它是一层「只调色」的封装
 *
 * 形态就是 Material 的 outlined text field：描边、16dp 圆角、标签在聚焦或有值时缩到
 * 0.8 并压到描边上、背后垫一块容器色把线咬断。这套行为由 `OutlinedTextField` 完整提供 ——
 * 标签动画、光标、选区、输入法、无障碍语义，一个不少。
 *
 * 之前这里是自己用 `BasicTextField` 画的。能画，但每一处都得自己兜：标签的高度、
 * 缩放基准、垫底的宽度、与输入文字的基线对齐、输入法的边界情况。这些在 Material 里
 * 已经被调到「不用想」，重画一遍只是把它们再错一遍。
 *
 * ## 为什么必须给容器色
 *
 * outlined 的标签是把**容器色**画在自己背后、盖住描边，才有「线被咬断」的样子。
 * 容器色若是透明，线就从字后面穿过去，看起来像没对齐。所以 [containerColor] 不是装饰，
 * 它得等于输入框所在面板的底色 —— 视觉上等同「无填充」，机制上才有那个缺口。
 *
 * @param value 当前文本
 * @param onValueChange 文本变化
 * @param label 浮动标签。未聚焦且为空时它就是占位符
 * @param enabled 不可点时描边与文字一起退到背景里
 * @param suffix 框内右侧的单位，例如「小时」。`null` 表示没有
 * @param containerColor 输入框的底色，应当与所在容器一致（见上）
 */
@Composable
fun InputBox(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    suffix: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
) {
    val colors = MaterialTheme.colorScheme

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        // 与 CSS 的 1rem 同值：16dp 正好是圆角阶梯里的 medium 一档。
        shape = MaterialTheme.shapes.medium,
        textStyle = MaterialTheme.typography.bodyLarge,
        label = { Text(text = label) },
        suffix = if (suffix != null) {
            {
                Text(
                    text = suffix,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.onSurface,
            unfocusedTextColor = colors.onSurface,
            disabledTextColor = colors.onSurfaceVariant,
            // 三态同色：输入框的底就是面板的底，聚焦时不该突然亮一块。
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            disabledContainerColor = containerColor,
            cursorColor = colors.primary,
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outline,
            disabledBorderColor = colors.outlineVariant,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.onSurfaceVariant,
            disabledLabelColor = colors.onSurfaceVariant,
        ),
    )
}
