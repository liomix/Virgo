package com.liomix.virgo.feature.proxy.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.liomix.virgo.ui.R
import kotlin.math.max
import kotlin.math.min

/**
 * 一个地理坐标。
 *
 * 只在「把节点摆到地图上」这一件事里用：节点没有经纬度，是我们从名字里的地区认出来的
 * （见 [NodeRegion]），认不出来就不摆 —— 不猜。
 */
@Immutable
data class GeoPoint(val lon: Float, val lat: Float)

/**
 * 铺进卡片的那一块世界。
 *
 * 底图用的是**等距圆柱投影**（经度 → x、纬度 → y 各自线性），所以一块窗口只要四个数：
 * 经度起点与跨度、纬度上界与跨度。宽高比不匹配卡片时靠拉伸解决 —— 这张图是装饰，
 * 不是能用来量距离的地图。
 */
@Immutable
data class GeoFrame(
    val lonMin: Float,
    val lonSpan: Float,
    val latMax: Float,
    val latSpan: Float,
) {
    /** 经度 → 0..1 的横向位置。 */
    fun xOf(lon: Float): Float = (lon - lonMin) / lonSpan

    /** 纬度 → 0..1 的纵向位置（北在上）。 */
    fun yOf(lat: Float): Float = (latMax - lat) / latSpan
}

/**
 * 决定「世界的哪一块铺进卡片」。
 *
 * 有标记就**框住所有标记**：节点全在东亚时，整张世界地图上那几个点会挤成一团，
 * 而框住之后香港到日本能拉开两百多 dp，名字才读得出来。没有标记时退回一个固定视角
 * （欧亚 + 澳洲），至少看起来是一张地图，而不是一片空白。
 *
 * @param aspect 卡片的宽高比。纬度跨度由它和经度跨度推出来，否则地图会被压扁。
 */
fun geoFrameFor(points: List<GeoPoint>, aspect: Float): GeoFrame {
    if (points.isEmpty()) {
        // 默认视角：欧洲到澳洲、北纬 70 到南纬 25。挑这一块是因为它装得下这类订阅里
        // 最常见的落点（东亚、东南亚、欧洲、澳洲），而看起来仍然是一张「世界地图」，
        // 不是被裁过的一角。
        val span = DefaultLonSpan
        val latSpan = span / aspect
        return GeoFrame(
            lonMin = DefaultCenterLon - span / 2,
            lonSpan = span,
            latMax = DefaultCenterLat + latSpan / 2,
            latSpan = latSpan,
        )
    }

    val lonMinPoint = points.minOf { it.lon }
    val lonMaxPoint = points.maxOf { it.lon }
    val latMinPoint = points.minOf { it.lat }
    val latMaxPoint = points.maxOf { it.lat }

    // 留白让标记不贴着卡片边；同时给一个跨度下限 —— 只有一个节点时不该把地图
    // 放大到「一片色块 + 一个点」。
    val span = min(max((lonMaxPoint - lonMinPoint) * FramePadding, MinLonSpan), MaxLonSpan)
    // 纬度跨度由宽高比推出来，这样一格经度与一格纬度在屏幕上是等长的 ——
    // 否则地图会被拉长或压扁，海岸线一变形就不像地图了。
    //
    // 但跨度大到接近半个地球时，等比推出来的纬度会越过南北极（跨过整个地球只剩空白），
    // 这时**宁可纵向拉一点**也要把经度方向装下：那张图只有 16% 的浓度，没人会去量它
    // 是不是等比，而少一颗标记是一眼就看得出来的。
    val latSpan = min(span / aspect, MaxLatSpan)
    val centerLat = (latMinPoint + latMaxPoint) / 2

    // 窗口不许露出球外：北边越过 88°、南边低过 -58°（南极不在底图里）都会剩一条空白。
    //
    // 这里必须自己夹，不能用 `coerceIn(low, high)`：跨度撑满球面时 low 会等于 high，
    // 一旦因为浮点误差跑到 high 之上就成了空区间 —— `coerceIn` 会抛异常，整页崩掉。
    val latMaxLow = GlobeSouthLimit + latSpan
    val latMax = if (latMaxLow >= GlobeNorthLimit) {
        GlobeNorthLimit
    } else {
        (centerLat + latSpan / 2).coerceIn(latMaxLow, GlobeNorthLimit)
    }

    return GeoFrame(
        lonMin = (lonMinPoint + lonMaxPoint) / 2 - span / 2,
        lonSpan = span,
        latMax = latMax,
        latSpan = latSpan,
    )
}

/**
 * 读出底图轮廓。
 *
 * 路径来自 Natural Earth 的 110m 陆地（`world-atlas` 的 TopoJSON），已解卷换日线、
 * 裁在地图两条边上、按 0.3° 抽稀 —— 在卡片的尺寸下，那点误差远小于一个像素。
 * 存成 `res/raw` 里的纯给 `PathParser` 用的字符串，比一串 VectorDrawable 的
 * `pathData` 好读，也不必为「换一个窗口看世界」去改素材。
 */
@Composable
internal fun rememberWorldMap(): Path {
    val resources = LocalContext.current.resources
    return remember(resources) {
        val data = resources.openRawResource(R.raw.world_map_path)
            .bufferedReader()
            .use { it.readText() }
        PathParser().parsePathString(data).toPath()
    }
}

/**
 * 把底图画进当前范围。
 *
 * 路径的坐标系是「经度 + 180 / 90 - 纬度」，也就是一张 360×180 的全图。这里按
 * [frame] 把它平移、缩放到卡片上，超出卡片的部分由卡片的圆角裁剪兜住。
 *
 * 描边宽度要按缩放折算：画布是缩放过的，`1.dp` 写进去会跟着缩成几十分之一。
 */
internal fun DrawScope.drawWorldMap(
    world: Path,
    frame: GeoFrame,
    fill: Color,
    coast: Color,
) {
    val scaleX = size.width / frame.lonSpan
    val scaleY = size.height / frame.latSpan

    withTransform({
        translate(
            left = -(frame.lonMin + LongitudeOrigin) * scaleX,
            top = -(LatitudeOrigin - frame.latMax) * scaleY,
        )
        scale(scaleX, scaleY, pivot = Offset.Zero)
    }) {
        drawPath(world, color = fill)
        drawPath(
            world,
            color = coast,
            // 半像素级的海岸线：它只是让陆地与海分得开，不该读成一条轮廓线。
            style = Stroke(width = CoastWidth.toPx() / scaleX),
        )
    }
}

/** 路径坐标的零点：x = 经度 + 180。 */
private const val LongitudeOrigin = 180f

/** 路径坐标的零点：y = 90 - 纬度。 */
private const val LatitudeOrigin = 90f

/** 只有一两个节点时的最小跨度：再小就只剩一块放大的色块了。 */
private const val MinLonSpan = 40f

/** 最大经度跨度：再大就转回原点，两头的标记会绕到彼此的边上。 */
private const val MaxLonSpan = 340f

/** 窗口的南北边界：北到 88°（留一点北极的空）、南到 -58°（底图里没有南极）。 */
private const val GlobeNorthLimit = 88f
private const val GlobeSouthLimit = -58f

/**
 * 最大纬度跨度：正好是南北边界的距离。
 *
 * 再大一点，窗口无论如何都会伸出球面 —— 那时不是露白边就是得把边界夹到自相矛盾。
 */
private const val MaxLatSpan = GlobeNorthLimit - GlobeSouthLimit

/** 默认视角的经度跨度与中心。 */
private const val DefaultLonSpan = 150f
private const val DefaultCenterLon = 70f
private const val DefaultCenterLat = 24f

/** 框住标记时的留白倍数。1.4 = 两侧各留 20%。 */
private const val FramePadding = 1.4f

/** 海岸线宽度。 */
private val CoastWidth = 0.6.dp
