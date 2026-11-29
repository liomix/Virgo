package com.liomix.virgo.feature.subscription.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import com.liomix.virgo.component.BottomPop
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonStyle
import com.liomix.virgo.component.InputBox
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.feature.subscription.data.Subscription

/**
 * 编辑一条订阅的底部面板：点卡片打开。
 *
 * ## 为什么是底部面板
 *
 * 它是一张表 —— 四个字段、可能还要看卡片上的用量做对照、键盘随时弹起收起。
 * 居中的弹层放不下这些：字段一多就被键盘顶出屏幕，也没法边看边改。
 * 底部面板从下方升起、可以拖走，正好是「改完就收」的动作。
 *
 * 高度随内容走（`ModalBottomSheet` 自己量），所以四个字段的面板就是四行多一点，
 * 不会撑成一张拉到顶的白纸。
 *
 * ## 删除为什么要按两次
 *
 * 删除不可撤销（订阅地址要重新找）。第一下只把「删除」换成「确定删除」，
 * 第二下才真删；收起面板就复原。比弹一个确认框轻，也不会误触。
 * 颜色上用 [ButtonStyle.Danger]（错误色的浅底），不用实心红 —— 实心只留给主操作。
 *
 * @param subscription 要编辑的那条；`null` = 面板收起
 * @param onSave 保存：名称、地址、自动更新间隔（小时）、UA（可空）
 * @param onDelete 删除这一条
 * @param onRefresh 立刻去拉一次用量
 */
@Composable
fun ConfigEditPop(
    subscription: Subscription?,
    onDismiss: () -> Unit,
    onSave: (id: String, name: String, url: String, autoUpdateHours: Int, userAgent: String?) -> Unit,
    onDelete: (id: String) -> Unit,
    onRefresh: (id: String) -> Unit,
) {
    // 退场动画期间 subscription 已经是 null 了，但面板还要画完那 300ms。
    // 留一份最后编辑的，面板的字段才不会被清空成一个空壳。
    var editing by remember { mutableStateOf<Subscription?>(null) }
    LaunchedEffect(subscription) {
        if (subscription != null) editing = subscription
    }

    // 面板开着时用最新的那条；收起动画期间退回最后编辑的那份。
    val current = subscription ?: editing ?: return

    // 字段用 `remember(id)` 起头：换一条订阅就重新初始化，同一个 id 的刷新（比如后台
    // 拉到了新用量）不会把用户正在改到一半的内容冲掉。
    var name by remember(current.id) { mutableStateOf(current.name) }
    var url by remember(current.id) { mutableStateOf(current.url) }
    var autoUpdateHours by remember(current.id) {
        mutableStateOf(current.autoUpdateHours.takeIf { it > 0 }?.toString().orEmpty())
    }
    var userAgent by remember(current.id) { mutableStateOf(current.userAgent.orEmpty()) }
    var confirmingDelete by remember(current.id) { mutableStateOf(false) }

    BottomPop(expanded = subscription != null, onDismissRequest = onDismiss) {
        // 与面板同色：输入框的容器色要把标签背后的描边咬断，两边必须一模一样。
        val panelColor = MaterialTheme.colorScheme.surfaceContainerLow

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Space.xl)
                .padding(bottom = Space.xxl),
        ) {
            Text(
                text = "编辑订阅",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(Space.md))

            InputBox(
                value = name,
                onValueChange = { name = it },
                label = "名称",
                containerColor = panelColor,
            )
            Spacer(Modifier.height(Space.md))
            InputBox(
                value = url,
                onValueChange = { url = it },
                label = "订阅地址",
                keyboardType = KeyboardType.Uri,
                containerColor = panelColor,
            )
            Spacer(Modifier.height(Space.md))
            InputBox(
                value = autoUpdateHours,
                onValueChange = { input -> autoUpdateHours = input.filter { it.isDigit() } },
                label = "自动更新间隔",
                suffix = "小时",
                keyboardType = KeyboardType.Number,
                containerColor = panelColor,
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
                onValueChange = { userAgent = it },
                label = "User-Agent（可选）",
                containerColor = panelColor,
            )

            Spacer(Modifier.height(Space.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    text = if (confirmingDelete) "确定删除" else "删除",
                    style = ButtonStyle.Danger,
                    onClick = {
                        if (confirmingDelete) {
                            onDismiss()
                            onDelete(current.id)
                        } else {
                            confirmingDelete = true
                        }
                    },
                )
                Spacer(Modifier.weight(1f))
                Button(
                    text = "立即更新",
                    style = ButtonStyle.Text,
                    onClick = { onRefresh(current.id) },
                )
                Spacer(Modifier.width(Space.xs))
                Button(
                    text = "保存",
                    onClick = {
                        val address = url.trim()
                        if (address.isNotEmpty()) {
                            onDismiss()
                            onSave(
                                current.id,
                                name.trim(),
                                address,
                                autoUpdateHours.toHours(),
                                userAgent.trim().takeIf { it.isNotEmpty() },
                            )
                        }
                    },
                    enabled = url.isNotBlank(),
                )
            }
        }
    }
}
