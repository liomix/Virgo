package com.liomix.virgo.feature.proxy

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.layout.BaseScreenList

/**
 * 代理页：策略组与节点。
 *
 * 有数据时走列表，没数据时是空状态 —— 两条分支都在这里，`state` 决定走哪条。
 */
@Composable
fun ProxyScreen(
    state: ProxyUiState,
    onImportConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(title = "代理", subtitle = "选择节点与策略组", modifier = modifier) {
        if (state.groups.isEmpty()) {
            item {
                EmptyState(
                    title = "还没有可用的策略组",
                    hint = "导入配置后，这里会按 proxy-groups 自动生成",
                    icon = Icons.Default.List,
                    action = {
                        Button(onClick = onImportConfig, shape = MaterialTheme.shapes.small) {
                            Text("导入配置")
                        }
                    },
                )
            }
        } else {
            items(state.groups.size, key = { state.groups[it] }) { index ->
                Text(text = state.groups[index])
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun ProxyScreenPreview() {
    VirgoTheme { ProxyScreen(state = ProxyUiState(), onImportConfig = {}) }
}
