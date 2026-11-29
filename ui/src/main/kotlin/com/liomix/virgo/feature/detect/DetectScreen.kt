package com.liomix.virgo.feature.detect

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.layout.BaseScreenList

/**
 * 检测页：ippure 的那张 IP 信息表。
 *
 * 表是它自己的页面渲染出来的（[IpTableWebView]），我们只提供**外面的容器**：
 * 一张 Card + 一个标题 + 刷新。注入的 CSS 把网站上除了这张表以外的东西全藏掉，
 * 连它自己的白底圆角投影也剥掉 —— 容器归我们，内容归它。
 *
 * 这一页没有 ViewModel：没有要跨页面共享的状态，也没有要落盘的东西。
 * 加载与高度都是视图自己的事，留在 [IpTableWebView] 里就够了。
 */
@Composable
fun DetectScreen(modifier: Modifier = Modifier) {
    val holder = remember { WebViewHolder() }

    BaseScreenList(modifier = modifier) {
        item {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "我的 IP",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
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
                Spacer(Modifier.height(Space.sm))
                IpTableWebView(holder = holder)
            }
        }
    }
}
