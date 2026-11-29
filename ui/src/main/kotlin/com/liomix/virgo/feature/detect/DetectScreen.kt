package com.liomix.virgo.feature.detect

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
fun DetectScreen(
    state: DetectUiState,
    onRunCheck: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseScreenList(modifier = modifier) {
        if (state.results.isEmpty()) {
            item {
                EmptyState(
                    title = "还没有检测记录",
                    hint = "跑一次检测后，结果会按时间列在这里",
                    action = {
                        Button(onClick = onRunCheck, shape = MaterialTheme.shapes.small) {
                            Text("开始检测")
                        }
                    },
                )
            }
        } else {
            items(state.results.size, key = { state.results[it] }) { index ->
                Text(text = state.results[index])
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun DetectScreenPreview() {
    VirgoTheme { DetectScreen(state = DetectUiState(), onRunCheck = {}) }
}
