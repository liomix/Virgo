package com.liomix.virgo.feature.proxy.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.liomix.virgo.component.Card
import com.liomix.virgo.designsystem.Space
import com.liomix.virgo.designsystem.VirgoTheme
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 节点区上方那张地图。
 *
 * ## 它回答的是"你在哪些地区"
 *
 * 下面那一片卡片能告诉你每个节点多快，但要说"我这些节点散在几个大洲"，一列名字要读二十行。
 * 地图一眼就说完：香港、日本、美国三个点铺开，中间是海。
 *
 * ## 为什么要自己画一张地图
 *
 * 现成的地图 SDK 要 key、要网络、要一个 3 MB 的依赖，而这里只要一条轮廓。底图是
 * Natural Earth 的 110m 陆地轮廓（见 [rememberWorldMap]），存成一条路径、按主题色染色，
 * 一百多 KB 的素材换掉了整套地图框架。
 *
 * ## 底色就是主题色
 *
 * 卡片的底取 `primaryContainer`，海面再压一层 `primary` 的淡渐变 —— 于是这张地图跟着
 * 主题色走：青绿主题下是薄荷海，切到蓝就是冷海。它的"默认色"与设置页里「背景 → 默认」
 * 那块色板说的是同一件事，不需要各自维护一份配色。
 *
 * ## 标记是事实，不是装饰
 *
 * 每颗标记对应一个**真的存在**的节点：地区是从节点名里认出来的（[regionOf]），认不出就
 * 不摆 —— 不会为了好看随手放几个点。一个地区只摆一颗（香港 01/02/03 是同一条线），
 * 选中的那颗画得最实、并带上它的延迟。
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
    val scheme = MaterialTheme.colorScheme

    Card(
        modifier = modifier,
        // 整张卡就是一张图：内边距交给里面的内容自己给，否则地图永远铺不到圆角边。
        contentPadding = PaddingValues(0.dp),
        // 这张卡画实底，不跟「卡片浓度」走：海底与陆地都只有一成多的浓度，底下再透出
        // 页面那道色雾，两层淡色叠起来会糊成一片看不出是地图。
        containerColor = scheme.primaryContainer,
        containerAlpha = 1f,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(MapCardDefaults.Aspect),
        ) {
            // 窗口只跟标记与卡片的宽高比有关；算一次，画布与标记共用同一份。
            val aspect = if (maxHeight > 0.dp) maxWidth / maxHeight else MapCardDefaults.Aspect
            val frame = remember(markers, aspect) {
                geoFrameFor(markers.map { it.point }, aspect)
            }
            val world = rememberWorldMap()

            Canvas(modifier = Modifier.fillMaxSize()) {
                // 海：主题色压一层从上到下变淡的雾，卡片才有"远处更深"的纵深。
                drawRect(
                    Brush.verticalGradient(
                        listOf(
                            scheme.primary.copy(alpha = MapCardDefaults.SeaTopAlpha),
                            scheme.primary.copy(alpha = MapCardDefaults.SeaBottomAlpha),
                        ),
                    ),
                )
                drawWorldMap(
                    world = world,
                    frame = frame,
                    fill = scheme.onPrimaryContainer.copy(alpha = MapCardDefaults.LandAlpha),
                    coast = scheme.onPrimaryContainer.copy(alpha = MapCardDefaults.CoastAlpha),
                )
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

/**
 * 把标记摆到地图上。
 *
 * 用 [Layout] 而不是一串 `offset`：标记是"以坐标为中心"的，而 `offset` 只能定左上角 ——
 * 要居中就得先知道自己的宽度，那正好是 [Layout] 的摆位阶段才拿得到的东西。
 *
 * 摆位时做两件事：**夹进卡片**（标注不能被圆角切掉半个字）与**上下错开**（两个地区离得
 * 近时，两张标签叠在一起谁也读不出）。
 */
@Composable
private fun MarkerLayer(
    markers: List<MapMarker>,
    frame: GeoFrame,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Layout(
        modifier = modifier,
        content = {
            markers.forEach { marker ->
                MarkerPill(marker = marker, onClick = { onSelect(marker.name) })
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val placeables = measurables.map {
            it.measure(Constraints(maxWidth = MapCardDefaults.LabelMaxWidth.roundToPx()))
        }
        val edge = MapCardDefaults.EdgeInset.roundToPx()
        val gap = MapCardDefaults.MarkerGap.roundToPx()

        layout(width, height) {
            val taken = ArrayList<MarkerBox>(placeables.size)

            placeables.forEachIndexed { index, placeable ->
                val marker = markers[index]
                val half = placeable.width / 2f

                // 夹进卡片用 clampTo 而不是 coerceIn：标签比卡片还宽时（极端字号下会有）
                // coerceIn 会因为「下界大于上界」直接抛异常。
                val centerX = (frame.xOf(marker.point.lon) * width)
                    .clampTo(edge + half, width - edge - half)
                var top = (frame.yOf(marker.point.lat) * height - placeable.height / 2f)
                    .clampTo(edge.toFloat(), (height - edge - placeable.height).toFloat())

                // 最多挪几次：再挤就该承认它们真的在一起了（同城的多条线已经按地区去重过）。
                val lowest = (height - edge - placeable.height).toFloat()
                var nudges = 0
                while (nudges < MarkerNudges &&
                    taken.any { it.intersects(centerX, top, placeable.width, placeable.height) }
                ) {
                    top = (top + placeable.height + gap).coerceAtMost(lowest)
                    nudges++
                }

                taken += MarkerBox(centerX, top, placeable.width, placeable.height)
                placeable.place(
                    x = (centerX - half).roundToInt(),
                    y = top.roundToInt(),
                )
            }
        }
    }
}

/** 夹在 [low]..[high] 之间；区间本身是反的（容器比内容还小）时取中线，绝不抛异常。 */
private fun Float.clampTo(low: Float, high: Float): Float =
    if (low >= high) (low + high) / 2 else coerceIn(low, high)

/** 一颗标签占过的区域，只用来判断"是不是叠上了"。 */
private class MarkerBox(
    private val cx: Float,
    private val top: Float,
    private val width: Int,
    private val height: Int,
) {
    fun intersects(centerX: Float, otherTop: Float, otherWidth: Int, otherHeight: Int): Boolean =
        abs(centerX - cx) < (width + otherWidth) / 2f &&
            top < otherTop + otherHeight && otherTop < top + height
}

/**
 * 一颗标记：延迟点 + 名字（选中的那颗换成实底、并把延迟一起写出来）。
 *
 * 没选中的用近白的底 —— 地图本身已经很淡，标签再淡就浮不起来了；底色从
 * `surfaceContainerLowest` 取，夜间自动翻成深色底，不需要两套值。
 */
@Composable
private fun MarkerPill(marker: MapMarker, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val selected = marker.selected
    val delay = marker.delay

    // 点按接在 Surface 内部而不是用 `Surface(onClick = …)`：后者会强制 48dp 的
    // 最小可点尺寸，一颗 22dp 高的标签会被撑成 48dp —— 地图上的标记就全错位了。
    Surface(
        shape = CircleShape,
        color = if (selected) {
            scheme.primary
        } else {
            scheme.surfaceContainerLowest.copy(alpha = MapCardDefaults.PillAlpha)
        },
        contentColor = if (selected) scheme.onPrimary else scheme.onSurface,
        shadowElevation = if (selected) 4.dp else 2.dp,
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(
                    horizontal = if (selected) Space.md else Space.sm,
                    vertical = if (selected) Space.xs else MapCardDefaults.PillVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!selected) {
                Box(
                    modifier = Modifier
                        .size(MapCardDefaults.DotSize)
                        .background(delayColor(delay), CircleShape),
                )
                Spacer(Modifier.width(Space.xs))
            }
            Text(
                // 选中的那颗把延迟写在名字后面：地图上的"我在用谁、它多快"是同一句话。
                text = if (selected && delay != null && delay > 0) {
                    "${marker.label} · $delay"
                } else {
                    marker.label
                },
                style = if (selected) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.labelSmall
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** [MapCard] 的默认规格。 */
object MapCardDefaults {
    /** 宽高比：比 3:2 略高，欧亚与澳洲能一起装进一屏。 */
    const val Aspect = 1.55f

    /** 海面：上浓下淡。 */
    const val SeaTopAlpha = 0.16f
    const val SeaBottomAlpha = 0.02f

    /** 陆地：只比海深一点点，靠海岸线分界 —— 再深就成了一张色块拼图。 */
    const val LandAlpha = 0.16f
    const val CoastAlpha = 0.26f

    /** 标签底色浓度：压在地图上要立得住，又不该像一张不透明的纸。 */
    const val PillAlpha = 0.9f

    /** 未选中标签的上下内边距：比选中那颗矮一档，主次才分得开。 */
    val PillVertical: Dp = 2.dp

    /** 延迟圆点直径。 */
    val DotSize: Dp = 5.dp

    /** 标签最大宽度：再长就把地图遮掉一半了。 */
    val LabelMaxWidth: Dp = 132.dp

    /** 标签与卡片边的距离。 */
    val EdgeInset: Dp = 8.dp

    /** 叠住时每次下移的间距。 */
    val MarkerGap: Dp = 2.dp

}

/** 标签最多挪几次就让它们叠着 —— 挪太多次会跑到离自己的点很远的地方。 */
private const val MarkerNudges = 3

@Preview(showBackground = true, backgroundColor = 0xFFFBF8FF)
@Composable
private fun MapCardPreview() {
    VirgoTheme {
        MapCard(
            markers = listOf(
                MapMarker("HK-01", "香港 01", GeoPoint(114.2f, 22.3f), 358, selected = false),
                MapMarker("US-01", "美国 03", GeoPoint(-100f, 38f), 237, selected = false),
                MapMarker("JP-01", "日本 02", GeoPoint(138f, 36.5f), 297, selected = false),
                MapMarker("TW-01", "中国台湾", GeoPoint(121f, 23.7f), 407, selected = true),
            ),
            onSelectNode = {},
            modifier = Modifier.padding(Space.lg),
        )
    }
}
