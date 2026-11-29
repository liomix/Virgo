package com.liomix.virgo.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.liomix.virgo.designsystem.Space

/**
 * 输入框：框上方一行小字，框里一条 1dp 描边。
 *
 * ## 标签为什么在框外
 *
 * 试过 Material 那种「标签浮到描边上、背后垫一块底色把线咬断」的做法，问题在底色：
 * outlined 输入框是靠**容器色**盖住描边的，容器色不透明，标签背后就是一块比周围更实的
 * 小方块；容器色若透明，描边又从字后面穿过去。面板本身是半透明的，这两条都露馅 ——
 * 用户看到的就是「字上去了，还带了个底」。
 *
 * 标签挪到框外之后，这一整套矛盾消失：没有东西要盖，也就没有底色；面板该多透还是多透。
 * 代价是每个字段多占一行字高，换来的是任何底色（实色、半透明、渐变）上都不会出错。
 *
 * 空态提示交给 [placeholder]（框内的灰字），它只在没有输入时出现，不会和标签打架。
 *
 * @param value 当前文本
 * @param onValueChange 文本变化
 * @param label 框上方的小字
 * @param enabled 不可点时描边与文字一起退到背景里
 * @param suffix 框内右侧的单位，例如「小时」。`null` 表示没有
 * @param placeholder 空态提示。`null` 表示不提示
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
    placeholder: String? = null,
) {
    val colors = MaterialTheme.colorScheme

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) colors.onSurfaceVariant else colors.onSurfaceVariant.copy(alpha = 0.55f),
        )
        Spacer(Modifier.height(Space.xs))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = if (placeholder != null) {
                {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            } else {
                null
            },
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
                // 全透明：面板是什么色，框里就是什么色。没有标签要咬断，就不需要容器色。
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                cursorColor = colors.primary,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.outline,
                disabledBorderColor = colors.outlineVariant,
            ),
        )
    }
}
