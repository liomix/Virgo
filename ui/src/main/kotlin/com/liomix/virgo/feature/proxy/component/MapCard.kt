package com.liomix.virgo.feature.proxy.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.component.Tooltip
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.delayToneOf
import com.liomix.virgo.designsystem.markColor
import com.liomix.virgo.designsystem.VirgoTheme
import kotlin.math.roundToInt

/**
 * 节点区上方那张地图。
 *
 * ## 它回答的是"你在哪些地区"
 *
 * 下面那一片卡片能告诉你每个节点多快，但要说"我这些节点散在几个大洲"，一列名字要读二十行。
 * 地图一眼就说完：香港、日本、美国几个点铺开，中间是海。
 *
 * ## 为什么是一张可以拖的地图
 *
 * 它只占一屏的三分之一，而节点可能散在半个地球。所以比例尺是固定的
 * （[MapCardDefaults.LonSpan]），手指能把地图拖到任意一处 —— 而不是把整个世界压进一张卡、
 * 每个大洲只剩几十像素。换节点时也不需要用户自己找：选中谁，视角就滑到谁身上
 * （见 [MapViewport.glideTo]）。
 *
 * ## 底图为什么不跟主题走
 *
 * 海与陆是两个指定的色值（[MapCardDefaults.Sea] / [MapCardDefaults.Land]）。地图的可读性
 * 靠的是"海比陆深"这一条，让它跟着强调色变，遇到玫红主题海就成了果冻。
 *
 * ## 点是什么
 *
 * 一颗点 = 一个地区里**真的有节点**。颜色就是那颗节点延迟的颜色（见 `DelayTone.markColor`）：
 * 绿快、蓝中、橙慢、灰没测过 —— 地图上不必点开任何东西就知道哪片儿能连。
 *
 * 点是在"发光"，不是套了一圈光晕：把同一个圆糊成一团光再压上清晰的那颗，边缘是渐隐的；
 * 光晕则是两个同心圆，一眼看得出是画的。选中的那颗糊得更大。
 *
 * @param markers 要摆的点，见 [mapMarkersOf]
 * @param onSelectNode 点一颗标记 = 切到那个节点
 */
@Composable
fun MapCard(
    markers: List<MapMarker>,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 选中的那颗是视角的目标；一个都没选中时看所有点的中点。
    val focus = remember(markers) {
        markers.firstOrNull { it.selected }?.point ?: overviewCenterOf(markers)
    }

    val viewport = remember {
        MapViewport(
            initialCenter = focus,
            lonSpan = MapCardDefaults.LonSpan,
            aspect = MapCardDefaults.Aspect,
        )
    }

    // 地图有两套底：深色下那套是用户指定的，翻的还是同一张图。判定跟 Switch 一样看
    // 背景色亮度，而不是 `isSystemInDarkTheme()` —— 主题里的「深色」是用户选的，可能不跟系统。
    val night = MaterialTheme.colorScheme.background.luminance() < NightLuminance
    val palette = if (night) MapPalette.Dark else MapPalette.Light

    // focus 变了 = 换了节点（或第一次拿到标记）→ 滑过去。
    // 只认 focus 的值：测速每出一条数都会换一代 markers，但中点没变，视角不会被拽走。
    LaunchedEffect(focus) { viewport.glideTo(focus) }

    Card(
        modifier = modifier,
        // 整张卡就是一张图：内边距交给里面的内容自己给，否则地图铺不到圆角边。
        contentPadding = PaddingValues(0.dp),
        containerColor = palette.sea,
        // 画实底：底图的两个颜色本来就不透明，半透明会让它们和页底色混在一起。
        containerAlpha = 1f,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(MapCardDefaults.Aspect),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(viewport, maxWidth, maxHeight) {
                        // 手指把地图拖走 = 窗口往反方向挪。像素 → 经纬度按当前视口换算，
                        // 所以不管哪个比例尺，拖动的"手感"都一样。
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()
                        detectDragGestures { change, drag ->
                            change.consume()
                            viewport.panBy(
                                deltaLon = -drag.x * viewport.lonSpan / width,
                                deltaLat = drag.y * viewport.latSpan / height,
                            )
                        }
                    },
            ) {
                val frame = geoFrameOf(viewport)
                val world = rememberWorldMap()

                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawWorldMap(world = world, frame = frame, land = palette.land)
                }

                MarkerLayer(
                    markers = markers,
                    frame = frame,
                    night = night,
                    onSelect = onSelectNode,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

/**
 * 摆点与 tooltip。
 *
 * 用 [Layout] 而不是一串 `offset`：点与 tooltip 都是"以坐标为中心"的，而 `offset` 只能
 * 定左上角 —— 要居中就得先知道自己的宽高，那正好是摆位阶段才拿得到的东西。
 */
@Composable
private fun MarkerLayer(
    markers: List<MapMarker>,
    frame: GeoFrame,
    night: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = markers.firstOrNull { it.selected }

    Layout(
        modifier = modifier,
        content = {
            markers.forEach { marker ->
                MarkerDot(
                    color = delayToneOf(marker.delay).markColor(night),
                    selected = marker.selected,
                    onClick = { onSelect(marker.name) },
                )
            }
            if (selected != null) {
                val delay = selected.delay?.takeIf { it > 0 }
                Tooltip(
                    text = selected.label,
                    // 颜色跟着那颗点：同一份延迟，点在哪儿、说的是谁，一眼对得上。
                    accent = delayToneOf(selected.delay).markColor(night),
                    detail = delay?.let { "$it ms" },
                )
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val edge = MapCardDefaults.EdgeInset.roundToPx()
        val tooltipMax = MapCardDefaults.TooltipMaxWidth.roundToPx()

        val placeables = measurables.mapIndexed { index, measurable ->
            measurable.measure(
                // tooltip 比点宽得多：给它一条上限，否则长名字会横穿整张卡。
                if (index < markers.size) Constraints() else Constraints(maxWidth = tooltipMax),
            )
        }

        layout(width, height) {
            placeables.forEachIndexed { index, placeable ->
                if (index < markers.size) {
                    val point = markers[index].point
                    placeable.place(
                        x = (frame.xOf(point.lon) * width - placeable.width / 2f).roundToInt(),
                        y = (frame.yOf(point.lat) * height - placeable.height / 2f).roundToInt(),
                    )
                    return@forEachIndexed
                }

                // 最后一个是 tooltip。
                val point = selected?.point ?: return@forEachIndexed
                val x = frame.xOf(point.lon) * width
                val y = frame.yOf(point.lat) * height

                // 点被拖出视野时不画：夹在边上的 tooltip 会变成一个没有主的标签。
                if (x < 0f || x > width || y < 0f || y > height) {
                    placeable.place(-placeable.width * 2, -placeable.height * 2)
                    return@forEachIndexed
                }

                val reach = MapCardDefaults.DotTouchSize.toPx() / 2 +
                    MapCardDefaults.TooltipGap.toPx()
                val maxLeft = width - edge - placeable.width
                val left = (x - placeable.width / 2f).roundToInt()
                    .coerceIn(edge, if (maxLeft > edge) maxLeft else edge)

                // 上面放不下就翻到点的下方：贴着卡顶的那一排点，tooltip 只能朝下长。
                val above = (y - reach - placeable.height).roundToInt()
                val below = (y + reach).roundToInt()
                val maxTop = height - edge - placeable.height
                val top = (if (above >= edge) above else below)
                    .coerceIn(edge, if (maxTop > edge) maxTop else edge)

                placeable.place(left, top)
            }
        }
    }
}

/**
 * 一颗标记：**一个会发光的点**，没有白边、没有光晕圈。
 *
 * 发光用一层径向渐变：中心是同色的半透明、到边上散成透明，再把清晰的那颗点压在上面。
 * 于是边缘是一条连续的渐隐光尾 —— 而"光晕"通常是几个同心圆叠出来的，两个圆的边界
 * 一眼看得出是画的。渐变在任何版本、任何渲染后端都画得出来，不必赌模糊滤镜。
 *
 * 选中的那颗光散得更开（[MapCardDefaults.SelectedGlowScale]），地图上不靠白边也不靠描边，
 * 靠"更亮"来区分。
 *
 * 可点区 24dp、可见的点只有 7dp：点要小到不挡地图，又得大到手指按得准。
 */
@Composable
private fun MarkerDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val density = LocalDensity.current
    val box = MapCardDefaults.DotTouchSize
    val scale = if (selected) MapCardDefaults.SelectedGlowScale else MapCardDefaults.GlowScale

    val radius = with(density) { MapCardDefaults.DotSize.toPx() } / 2
    val glowRadius = radius * scale
    val glowCenter = with(density) { Offset(box.toPx() / 2, box.toPx() / 2) }

    // 光只跟"颜色 + 大小"有关，记住它：拖动时这些点每帧都在重绘。
    val glow = remember(color, glowRadius, glowCenter) {
        Brush.radialGradient(
            colorStops = arrayOf(
                0f to color.copy(alpha = MapCardDefaults.GlowCoreAlpha),
                0.45f to color.copy(alpha = MapCardDefaults.GlowMidAlpha),
                1f to Color.Transparent,
            ),
            center = glowCenter,
            radius = glowRadius,
        )
    }

    Canvas(
        modifier = Modifier
            .size(box)
            .clip(CircleShape)
            .clickable(onClickLabel = "选择该节点", onClick = onClick),
    ) {
        drawCircle(brush = glow, radius = glowRadius, center = glowCenter)
        drawCircle(color = color, radius = radius, center = glowCenter)
    }
}

/**
 * 底图的两套配色。
 *
 * 两个都是指定的固定色，不跟强调色走 —— 地图的可读性靠"海比陆深"这一条，让它跟着主题色
 * 变，遇到玫红主题海就成了果冻。深色那套不是把浅色调暗算出来的：蓝要更沉、陆要更偏墨绿，
 * 单纯降亮度会让两者糊成一块。
 */
@Immutable
data class MapPalette(val sea: Color, val land: Color) {
    companion object {
        val Light = MapPalette(sea = Color(0xFF98D4E9), land = Color(0xFFE3EBD1))
        val Dark = MapPalette(sea = Color(0xFF202736), land = Color(0xFF304758))
    }
}

/** 背景亮度过这条线就算深色。与 `Switch` 判定日夜用的是同一个阈值。 */
private const val NightLuminance = 0.5f

/** [MapCard] 的默认规格。 */
object MapCardDefaults {
    /** 卡片的宽高比。 */
    const val Aspect = 1.55f

    /**
     * 一屏显示多少经度。
     *
     * 70° 大约是「伦敦到新德里」的宽度：一次看两三个地区，够判断分布，又不至于把海岸线
     * 压成一团。地图可以拖，所以不需要一次装下整个世界。
     */
    const val LonSpan = 70f

    /** 点的直径。 */
    val DotSize: Dp = 7.dp

    /** 可点区：点很小，这一圈负责"按得准"。 */
    val DotTouchSize: Dp = 24.dp

    /** 光的半径倍数（相对点的半径）。越大，光尾越长。 */
    const val GlowScale = 2.6f

    /** 选中那颗光更大：地图上不靠白边、不靠描边，靠"更亮"。 */
    const val SelectedGlowScale = 3.6f

    /** 光心的浓度：点本身会盖住最里面那一点，所以这里可以给足。 */
    const val GlowCoreAlpha = 0.55f

    /** 光腰的浓度：这一段才是"看得见的发光"，衰减太快会读成一个描边。 */
    const val GlowMidAlpha = 0.18f

    val TooltipMaxWidth: Dp = 200.dp

    /** tooltip 与点之间的空隙。 */
    val TooltipGap: Dp = 6.dp

    /** tooltip 与卡片边的距离。 */
    val EdgeInset: Dp = 8.dp
}

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun MapCardPreview() {
    VirgoTheme {
        MapCard(
            markers = listOf(
                MapMarker("HK-01", "香港 · 01", GeoPoint(114.2f, 22.3f), 358, selected = true),
                MapMarker("JP-01", "日本", GeoPoint(138f, 36.5f), 297, selected = false),
                MapMarker("SG-01", "新加坡", GeoPoint(103.8f, 1.4f), null, selected = false),
            ),
            onSelectNode = {},
            modifier = Modifier.padding(Space.lg),
        )
    }
}
