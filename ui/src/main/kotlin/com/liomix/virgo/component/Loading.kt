package com.liomix.virgo.component

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.liomix.virgo.ui.R
import kotlinx.coroutines.delay

/**
 * 加载中：一段循环动画；等太久就换成一句说明 + 重试。
 *
 * ## 为什么要有「等太久」这一档
 *
 * 光转圈的问题不是难看，是它**没有终点**：用户不知道是网慢、是卡死、还是这一页本来就这样。
 * 十秒之后画面自己换成 [EmptyState]，等于替用户下一个结论 ——「这次没成」，并给出重试。
 * 转圈是「请稍等」，空白页是「别等了」，两者不能混为一谈。
 *
 * 计时器归组件自己管：调用方只决定「要不要显示 Loading」，不用搭一个十秒的定时器，
 * 也不用管重试之后怎么把计时器清零 —— 重试按钮自己会重置。
 *
 * ## 用法
 *
 * ```kotlin
 * if (state.loading) Loading(onRetry = viewModel::refresh)
 * ```
 *
 * 尺寸由调用方给（它自己不铺满）：`Modifier.fillMaxWidth().height(240.dp)` 之类。
 *
 * @param onRetry 超时后的重试动作；`null` 表示这一页重试也没用（那就只说明情况，不给按钮）
 */
@Composable
fun Loading(
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
) {
    // `attempt` 是计时器的 key：重试时 +1，效果就是「清掉超时状态、重新数一遍」。
    var attempt by remember { mutableIntStateOf(0) }
    var timedOut by remember { mutableStateOf(false) }

    LaunchedEffect(attempt) {
        timedOut = false
        delay(LoadingDefaults.TimeoutMs)
        timedOut = true
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (!timedOut) {
            LottieIcon(
                rawRes = R.raw.loading,
                size = LoadingDefaults.Size,
                // 素材是纯白的：按主题色染一遍，深浅两套主题里都看得见。
                tint = MaterialTheme.colorScheme.primary,
                // 转圈要一直转：它是「还没结束」的唯一表达。
                iterations = LottieConstants.IterateForever,
                contentDescription = LoadingDefaults.Description,
            )
        } else {
            EmptyState(
                title = LoadingDefaults.TimeoutTitle,
                hint = LoadingDefaults.TimeoutHint,
                action = if (onRetry == null) {
                    null
                } else {
                    {
                        Button(
                            text = LoadingDefaults.RetryLabel,
                            onClick = {
                                attempt++
                                onRetry()
                            },
                            style = ButtonStyle.Tonal,
                        )
                    }
                },
            )
        }
    }
}

/** [Loading] 的默认规格与文案。 */
object LoadingDefaults {
    /** 循环动画的边长。比空状态插画小一档：它是「进行中」，不是「一页的主角」。 */
    val Size: Dp = 96.dp

    /** 超过这个时间就认为这次不会成了。 */
    const val TimeoutMs = 10_000L

    /** 读屏念的那句：动画本身是装饰，但它表达的是「正在加载」，该被念出来。 */
    const val Description = "正在加载"

    const val TimeoutTitle = "还没能加载出来"

    const val TimeoutHint = "网络有点慢，或者对方暂时没有响应"

    const val RetryLabel = "重试"
}
