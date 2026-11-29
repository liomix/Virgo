package com.liomix.virgo.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * 需要自己画的图标：几何要调（缩放、镜像），`material-icons-core` 给不了。
 *
 * 路径取自 Material 原文，只做等比缩放，不改任何控制点 —— 所以它仍然是可以
 * 拿来对照官方 SVG 的那一份，而不是「看起来差不多」的手绘。
 */
object VirgoIcons {

    /**
     * 折角返回箭头（Material 的 ArrowBackIos，随书写方向镜像）。
     *
     * 为什么不用 `material-icons-core` 里的 `ArrowBack`：那颗是「一根横线 + 一个折角」，
     * 在只有一行的顶栏里会读成两条笔画；顶栏要的只是一个折角。
     *
     * 缩到 0.85：这颗箭头的内容本身就有 11×18.5，比同一栏里 24dp 的圆形图标还高，
     * 不缩会在标题旁边显得「大一号」。缩放是绕视框中心做的，落点不变。
     */
    val Back: ImageVector by lazy {
        ImageVector.Builder(
            name = "Back",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = true,
        )
            .group(scaleX = 0.85f, scaleY = 0.85f, pivotX = 12f, pivotY = 12f) {
                path(fill = SolidColor(Color.Black)) {
                    moveTo(16.62f, 2.99f)
                    curveToRelative(-0.49f, -0.49f, -1.28f, -0.49f, -1.77f, 0f)
                    lineTo(6.54f, 11.3f)
                    curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                    lineToRelative(8.31f, 8.31f)
                    curveToRelative(0.49f, 0.49f, 1.28f, 0.49f, 1.77f, 0f)
                    reflectiveCurveToRelative(0.49f, -1.28f, 0f, -1.77f)
                    lineTo(9.38f, 12f)
                    lineToRelative(7.25f, -7.25f)
                    curveToRelative(0.48f, -0.48f, 0.48f, -1.28f, -0.01f, -1.76f)
                    close()
                }
            }
            .build()
    }
}
