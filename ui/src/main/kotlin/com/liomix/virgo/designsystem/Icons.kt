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
    val Back: ImageVector by lazy {        ImageVector.Builder(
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

    /**
     * 电源符号：一圈不闭合的环 + 中间一竖。
     *
     * `material-icons-core` 只带几十个常用图标，里面没有这一颗 —— 而「启动 / 停止」
     * 要的就是它：播放三角是「开始播放」，电源键才是「把设备接上」。
     */
    val Power: ImageVector by lazy {
        ImageVector.Builder(
            name = "Power",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        )
            .apply {
                // 中间那一竖。
                path(fill = SolidColor(Color.Black)) {
                    moveTo(13f, 3f)
                    horizontalLineTo(11f)
                    verticalLineTo(13f)
                    horizontalLineTo(13f)
                    close()
                }
                // 外环：从缺口处起笔，绕一圈回到起点。
                path(fill = SolidColor(Color.Black)) {
                    moveTo(17.83f, 5.17f)
                    lineToRelative(-1.42f, 1.42f)
                    curveTo(17.99f, 7.86f, 19f, 9.81f, 19f, 12f)
                    curveToRelative(0f, 3.87f, -3.13f, 7f, -7f, 7f)
                    reflectiveCurveToRelative(-7f, -3.13f, -7f, -7f)
                    curveToRelative(0f, -2.19f, 1.01f, -4.14f, 2.58f, -5.42f)
                    lineTo(6.17f, 5.17f)
                    curveTo(4.23f, 6.82f, 3f, 9.26f, 3f, 12f)
                    curveToRelative(0f, 4.97f, 4.03f, 9f, 9f, 9f)
                    reflectiveCurveToRelative(9f, -4.03f, 9f, -9f)
                    curveToRelative(0f, -2.74f, -1.23f, -5.18f, -3.17f, -6.83f)
                    close()
                }
            }
            .build()
    }
}
