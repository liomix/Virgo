package com.liomix.virgo.feature.detect

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.liomix.virgo.designsystem.LocalAppearance
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.isDark
import com.liomix.virgo.layout.BaseScreenList

/**
 * 检测页：ippure 的那张 IP 信息表。
 *
 * 内容由 [IpTableWebView] 从它的页面上取来，**直接铺在页面底色上**，不再套一层卡片：
 * 这张表自己就有分组带子（位置、系数、指纹各一组），再裹一张卡就是框套框；
 * 而且展开后有三屏高 —— 三屏高的圆角不表达「一块东西」，只表达「一个网页」。
 * 页面顶部只留一行标题与刷新，剩下的全交给内容。
 *
 * 这一页没有 ViewModel：没有要跨页面共享的状态，也没有要落盘的东西。
 * 加载与高度都是视图自己的事，留在 [IpTableWebView] 里就够了。
 */
@Composable
fun DetectScreen(modifier: Modifier = Modifier) {
    val holder = remember { WebViewHolder() }
    val dark = LocalAppearance.current.appearance.mode.isDark()

    BaseScreenList(modifier = modifier) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "我的 IP",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { holder.webView?.reload() }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "重新加载",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            IpTableWebView(
                holder = holder,
                dark = dark,
                modifier = Modifier.padding(top = Space.sm),
            )
        }
    }
}
