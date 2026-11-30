package com.liomix.virgo.feature.proxy.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space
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
 * 靠的是"海比陆深"这一条，让它跟着强调色变，遇到玫红主题海就成了果冻。主题色留给
 * 选中那颗点与 tooltip。
 *
 * ## 标记是事实，不是装饰
 *
 * 每颗点对应一个**真的存在**的节点：地区是从节点名里认出来的（[regionOf]），认不出就不摆。
 * 平时只有一颗小点，选中那颗才展开 tooltip 说清"是哪一个、多快" —— 十几个地区各挂一条
 * 标签的话，地图就成标签墙了。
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

    // focus 变了 = 换了节点（或第一次拿到标记）→ 滑过去。
    // 只认 focus 的值：测速每出一条数都会换一代 markers，但中点没变，视角不会被拽走。
    LaunchedEffect(focus) { viewport.glideTo(focus) }

    Card(
        modifier = modifier,
        // 整张卡就是一张图：内边距交给里面的内容自己给，否则地图铺不到圆角边。
        contentPadding = PaddingValues(0.dp),
        containerColor = MapCardDefaults.Sea,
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
                    drawWorldMap(world = world, frame = frame, land = MapCardDefaults.Land)
                }

                MarkerLayer(
                    markers = markers,
                    frame = frame,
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
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = markers.firstOrNull { it.selected }

    Layout(
        modifier = modifier,
        content = {
            markers.forEach { marker ->
                MarkerDot(
                    selected = marker.selected,
                    onClick = { onSelect(marker.name) },
                )
            }
            if (selected != null) MapTooltip(selected)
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
 * 一颗标记：白边 + 深色小点；选中的那颗大一号、换上主题色，外加一圈很淡的光晕。
 *
 * 可点区 24dp、可见的点只有 7dp —— 点要小到不挡地图，又得大到手指按得准，所以两个尺寸分开。
 */
@Composable
private fun MarkerDot(selected: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    val size = if (selected) MapCardDefaults.SelectedDotSize else MapCardDefaults.DotSize

    Box(
        modifier = Modifier
            .size(MapCardDefaults.DotTouchSize)
            .clip(CircleShape)
            .clickable(onClickLabel = "选择该节点", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(MapCardDefaults.HaloSize)
                    .background(accent.copy(alpha = MapCardDefaults.HaloAlpha), CircleShape),
            )
        }
        // 白边压在陆地上也能分清，所以它是一圈实在的白，不是描边。
        Box(
            modifier = Modifier
                .size(size)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(size - MapCardDefaults.RingWidth)
                    .background(if (selected) accent else MapCardDefaults.Dot, CircleShape),
            )
        }
    }
}

/** 选中的那个节点的名字与延迟。 */
@Composable
private fun MapTooltip(marker: MapMarker) {
    val delay = marker.delay

    Surface(
        shape = RoundedCornerShape(MapCardDefaults.TooltipRadius),
        color = MapCardDefaults.TooltipBackground,
        contentColor = MapCardDefaults.TooltipText,
        shadowElevation = MapCardDefaults.TooltipElevation,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.sm, vertical = Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = marker.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (delay != null && delay > 0) {
                Spacer(Modifier.width(Space.xs))
                Text(
                    text = "$delay ms",
                    style = MaterialTheme.typography.labelSmall,
                    // 延迟在这儿不做四档染色：tooltip 的底是固定的浅色，而语义色跟着明暗
                    // 翻面，深色模式下那几档落在浅底上会糊掉。
                    color = MapCardDefaults.TooltipMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** [MapCard] 的默认规格。 */
object MapCardDefaults {
    /** 海洋。指定的固定色，不跟主题走。 */
    val Sea = Color(0xFF98D4E9)

    /** 陆地。同上。 */
    val Land = Color(0xFFE3EBD1)

    /** 未选中那颗点的填充：压在白边里，两种底色上都立得住。 */
    val Dot = Color(0xFF3C4B5C)

    /** 卡片的宽高比。 */
    const val Aspect = 1.55f

    /**
     * 一屏显示多少经度。
     *
     * 70° 大约是「伦敦到新德里」的宽度：一次看两三个地区，够判断分布，又不至于把海岸线
     * 压成一团。地图可以拖，所以不需要一次装下整个世界。
     */
    const val LonSpan = 70f

    const val HaloAlpha = 0.22f

    /** 可见的点。 */
    val DotSize: Dp = 7.dp

    /** 选中那颗大一号。 */
    val SelectedDotSize: Dp = 9.dp

    /** 点外圈白边的宽度（从点里扣）。 */
    val RingWidth: Dp = 2.dp

    /** 可点区：点很小，这一圈负责"按得准"。 */
    val DotTouchSize: Dp = 24.dp

    /** 选中那颗的光晕直径。 */
    val HaloSize: Dp = 18.dp

    /** tooltip 的底色与字色：底图永远是浅色，所以它也不跟明暗翻面。 */
    val TooltipBackground = Color(0xFFFCFDFB)
    val TooltipText = Color(0xFF1F2A33)
    val TooltipMuted = Color(0xFF6B7885)

    val TooltipRadius: Dp = 12.dp
    val TooltipElevation: Dp = 6.dp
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
