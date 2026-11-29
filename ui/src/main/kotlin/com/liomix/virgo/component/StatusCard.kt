package com.liomix.virgo.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme

/**
 * 首页主状态卡：状态灯 + 标题 + 说明 + 整行操作按钮。
 *
 * 颜色全部走语义色（running / stopped），不写死红绿 —— 涨跌色的约定留给业务层决定。
 */
@Composable
fun StatusCard(
    running: Boolean,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    actionEnabled: Boolean = true,
) {
    val accent by animateColorAsState(
        targetValue = if (running) VirgoTheme.colors.running else VirgoTheme.colors.stopped,
        animationSpec = tween(Motion.Medium),
        label = "statusAccent",
    )
    val soft by animateColorAsState(
        targetValue = if (running) VirgoTheme.colors.runningSoft else VirgoTheme.colors.stoppedSoft,
        animationSpec = tween(Motion.Medium),
        label = "statusSoft",
    )
    val dotSize by animateDpAsState(
        targetValue = if (running) 12.dp else 10.dp,
        animationSpec = tween(Motion.Medium),
        label = "statusDot",
    )

    VirgoCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(soft),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(accent),
                )
            }
            Spacer(Modifier.width(Space.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(Modifier.height(Space.lg))

        Button(
            onClick = onAction,
            enabled = actionEnabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (running) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            ),
        ) {
            Text(text = actionLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}
