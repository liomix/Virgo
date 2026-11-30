package com.liomix.virgo.feature.proxy.component

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.ui.R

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
 * 经度起点与跨度、纬度上界与跨度。宽高比不匹配卡片时靠拉伸解决 —— 这是一张小地图，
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
 * 地图的视角：一个中心 + 一屏看多宽。
 *
 * 只平移，不缩放 —— 双指缩放要处理第二根手指、缩放锚点与边界回弹，而这里的用处是
 * 「看看我的节点散在哪儿」，一档固定的比例尺就够了。
 *
 * 中心是可变状态：拖动时直接改它（跟手），切换节点时 [glideTo] 滑过去（看得出是"跳到了
 * 那个点"，而不是毫无过渡地换了一张图）。
 */
@Stable
class MapViewport(
    initialCenter: GeoPoint,
    val lonSpan: Float,
    aspect: Float,
) {
    /** 纬度跨度由宽高比推出来：一格经度与一格纬度在屏幕上是等长的。 */
    val latSpan: Float = lonSpan / aspect

    var center: GeoPoint by mutableStateOf(clamp(initialCenter))
        private set

    /** 手指把地图拖走 = 窗口往反方向挪。 */
    fun panBy(deltaLon: Float, deltaLat: Float) {
        center = clamp(GeoPoint(center.lon + deltaLon, center.lat + deltaLat))
    }

    /** 滑到某一点。纯平移，用 [animate] 自己做补间，不额外持有 Animatable。 */
    suspend fun glideTo(target: GeoPoint) {
        val from = center
        val to = clamp(target)
        if (from == to) return

        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(Motion.Slow, easing = Motion.Emphasized),
        ) { fraction, _ ->
            center = GeoPoint(
                lon = from.lon + (to.lon - from.lon) * fraction,
                lat = from.lat + (to.lat - from.lat) * fraction,
            )
        }
    }

    /** 窗口不许伸出球外：出去之后底图边上就是空白，一眼假。 */
    private fun clamp(point: GeoPoint): GeoPoint = GeoPoint(
        lon = clampAxis(point.lon, lonSpan, GlobeWestLimit, GlobeEastLimit),
        lat = clampAxis(point.lat, latSpan, GlobeSouthLimit, GlobeNorthLimit),
    )

    /** 单轴夹取：跨度撑满时区间会退化成一个点，取中点，绝不构造空区间。 */
    private fun clampAxis(value: Float, span: Float, low: Float, high: Float): Float {
        val half = span / 2
        val min = low + half
        val max = high - half
        return if (min >= max) (min + max) / 2 else value.coerceIn(min, max)
    }
}

/** 窗口的四周：底图的边界。南极不在底图里，所以南边停在 -58°。 */
private const val GlobeWestLimit = -180f
private const val GlobeEastLimit = 180f
private const val GlobeNorthLimit = 88f
private const val GlobeSouthLimit = -58f

/** 由视角算出窗口。 */
fun geoFrameOf(viewport: MapViewport): GeoFrame = GeoFrame(
    lonMin = viewport.center.lon - viewport.lonSpan / 2,
    lonSpan = viewport.lonSpan,
    latMax = viewport.center.lat + viewport.latSpan / 2,
    latSpan = viewport.latSpan,
)

/**
 * 读出底图轮廓。
 *
 * 路径来自 Natural Earth 的 110m 陆地（`world-atlas` 的 TopoJSON），已解卷换日线、
 * 裁在地图两条边上、按 0.3° 抽稀 —— 在卡片的尺寸下，那点误差远小于一个像素。
 * 存成 `res/raw` 里的纯路径字符串交给 `PathParser`，比一串 VectorDrawable 的
 * `pathData` 好读，也不必为「换一个视角」去改素材。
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
 * 把陆地画进当前窗口。
 *
 * 路径的坐标系是「经度 + 180 / 90 - 纬度」，也就是一张 360×180 的全图。这里按 [frame]
 * 把它平移、缩放到卡片上，超出卡片的部分由卡片的圆角裁掉。
 */
internal fun DrawScope.drawWorldMap(world: Path, frame: GeoFrame, land: Color) {
    val scaleX = size.width / frame.lonSpan
    val scaleY = size.height / frame.latSpan

    withTransform({
        translate(
            left = -(frame.lonMin + LongitudeOrigin) * scaleX,
            top = -(LatitudeOrigin - frame.latMax) * scaleY,
        )
        scale(scaleX, scaleY, pivot = Offset.Zero)
    }) {
        drawPath(world, color = land)
    }
}

/** 路径坐标的零点：x = 经度 + 180。 */
private const val LongitudeOrigin = 180f

/** 路径坐标的零点：y = 90 - 纬度。 */
private const val LatitudeOrigin = 90f
