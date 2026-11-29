package com.liomix.virgo.feature.subscription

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

@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onAddSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(title = "订阅", subtitle = "订阅链接与自动更新", modifier = modifier) {
        if (state.subscriptions.isEmpty()) {
            item {
                EmptyState(
                    title = "还没有订阅",
                    hint = "导入订阅链接后，可以在这里更新与管理",
                    icon = Icons.Default.List,
                    action = {
                        Button(onClick = onAddSubscription, shape = MaterialTheme.shapes.small) {
                            Text("添加订阅")
                        }
                    },
                )
            }
        } else {
            items(state.subscriptions.size, key = { state.subscriptions[it] }) { index ->
                Text(text = state.subscriptions[index])
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun SubscriptionScreenPreview() {
    VirgoTheme { SubscriptionScreen(state = SubscriptionUiState(), onAddSubscription = {}) }
}
