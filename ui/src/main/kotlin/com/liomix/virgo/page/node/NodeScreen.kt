package com.liomix.virgo.page.node

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.model.TunnelMode
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.component.SectionHeader
import com.liomix.virgo.component.SegmentedRow
import com.liomix.virgo.layout.ListPage

/**
 * 代理页：模式切换 + 策略组列表。
 *
 * 目前没有数据源，用空状态占位；接入后把 `EmptyState` 换成
 * `items(groups, key = { it.name })` 即可，列表模板不用动。
 */
@Composable
fun NodeScreen() {
    var mode by remember { mutableStateOf(TunnelMode.Rule) }

    ListPage(title = "节点", subtitle = "选择节点与策略组") {
        item {
            SegmentedRow(
                options = TunnelMode.entries,
                selected = mode,
                onSelect = { mode = it },
            ) { it.label }
        }

        item { SectionHeader("策略组") }

        item {
            EmptyState(
                title = "还没有可用的策略组",
                hint = "导入配置后，这里会按 proxy-groups 自动生成",
                icon = Icons.Default.List,
                action = {
                    Button(
                        onClick = {},
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text("导入配置")
                    }
                },
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun NodeScreenPreview() {
    VirgoTheme { NodeScreen() }
}
