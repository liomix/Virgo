package com.liomix.virgo.feature.subscription

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.liomix.virgo.component.Button
import com.liomix.virgo.component.ButtonIcon
import com.liomix.virgo.component.EmptyState
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.layout.BaseScreenList
import com.liomix.virgo.ui.R

@Composable
fun SubscriptionScreen(
    state: SubscriptionUiState,
    onAddSubscription: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(modifier = modifier) {
        if (state.subscriptions.isEmpty()) {
            item {
                EmptyState(
                    title = "还没有订阅",
                    hint = "导入订阅链接后，可以在这里更新与管理",
                    action = {
                        Button(
                            text = "添加订阅",
                            onClick = onAddSubscription,
                            icon = ButtonIcon.Animated(R.raw.add),
                        )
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
