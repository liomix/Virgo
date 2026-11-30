package com.liomix.virgo.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush

/**
 * 默认背景：主题底色之上再压一层很淡的主题色雾。
 *
 * ## 为什么不是一块纯色
 *
 * 页面底色原本是 `background` 一档中性色 —— 换主题色时，**只有按钮和几个字变**，占了八成
 * 面积的底色纹丝不动，于是「换主题」看起来像换了个点缀，不像换了一套皮肤。压一层色雾之后，
 * 底色自己跟着色相走：同一个界面在青绿和玫红下是两种气质，而文字的对比度几乎没动
 * （雾最浓处也只有三成透明度，且压在最亮的角落里）。
 *
 * ## 为什么是这条对角线
 *
 * 左上浓、中段近乎素白、右下再回一点。一条单向渐变会让页面看起来「一半有颜色一半没有」；
 * 起手浓、落尾淡，视线从标题区掠过时先遇到色，往下读到内容时已经安静下来。
 *
 * 设置页里那个「背景 → 默认」的色板画的就是它 —— 预览与真身同一份，不是两处各调一遍。
 */
@Composable
fun defaultBackdrop(): Brush {
    val tint = MaterialTheme.colorScheme.primary
    return Brush.linearGradient(
        colorStops = arrayOf(
            0f to tint.copy(alpha = 0.26f),
            0.45f to tint.copy(alpha = 0.05f),
            1f to tint.copy(alpha = 0.11f),
        ),
    )
}
