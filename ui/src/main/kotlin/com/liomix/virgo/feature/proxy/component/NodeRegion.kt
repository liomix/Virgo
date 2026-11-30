package com.liomix.virgo.feature.proxy.component

import androidx.compose.runtime.Immutable
import com.liomix.virgo.common.withoutNodePrefix
import com.liomix.virgo.data.model.ProxyNode

/**
 * 一个能被摆到地图上的地区。
 *
 * [key] 用来去重：同一个地区有好几个节点（香港 01 / 02 / 03），地图上只该有一颗点。
 */
@Immutable
internal data class NodeRegion(
    val key: String,
    /** 地区名。地图上的标记用它，而不是节点全名 —— 一颗点标的是"哪儿"。 */
    val label: String,
    val point: GeoPoint,
)

/**
 * 地图的一颗标记。
 *
 * 三样东西分得很开：[name] 是节点身份（点击、选中判定都靠它），[label] 只是显示名
 * （可能已经被「节点前缀过滤」洗过），[point] 是它落在地图上的哪儿。
 */
@Immutable
data class MapMarker(
    val name: String,
    val label: String,
    val point: GeoPoint,
    val delay: Int?,
    val selected: Boolean,
)

/**
 * 从节点名里认出地区。
 *
 * 节点没有经纬度，配置里也没有。能用的只有名字 —— 机场的命名习惯里几乎一定带着地区
 * （`🇭🇰 香港 01`、`JP-Tokyo`、`新加坡 · 直连`）。所以这里做一张关键词表，**认不出就不摆**，
 * 绝不猜：猜错会让人以为自己在用日本的节点。
 *
 * 匹配顺序按关键词长度从长到短 —— 「印度尼西亚」必须先于「印度」被看到，否则雅加达会
 * 被摆到新德里。两个字母的代码（`HK` / `JP`）只认大写且两侧不是字母：名字里的 `IN`
 * 是印度，`Singapore` 里的 `in` 不是。
 */
internal fun regionOf(name: String): NodeRegion? {
    KeywordTable.forEach { (keyword, region) ->
        if (name.contains(keyword, ignoreCase = true)) return region
    }
    CodeTable.forEach { (code, region) ->
        if (code.containsMatchIn(name)) return region
    }
    return null
}

/**
 * 把这一片节点变成地图上的标记。
 *
 * 规则只有两条：**一个地区一颗**（香港 01/02/03 是同一条线，画三颗只会互相压住），
 * 以及**选中的那颗画在最上层**（排在最后，`Layout` 按顺序摆位，后摆的盖住先摆的）。
 *
 * 有几颗就是几颗，不设上限：地图上少了某一地区，读起来就成了"我没有那儿的节点"。
 */
internal fun mapMarkersOf(
    nodes: List<ProxyNode>,
    stripPrefix: Boolean,
): List<MapMarker> {
    val selectedNode = nodes.firstOrNull { it.selected }
    val selectedRegion = selectedNode?.let { regionOf(it.name) }

    val used = mutableSetOf<String>()
    val selected = if (selectedNode != null && selectedRegion != null) {
        used += selectedRegion.key
        markerOf(selectedNode, selectedRegion, stripPrefix, selected = true)
    } else {
        null
    }

    val others = mutableListOf<MapMarker>()
    for (node in nodes) {
        val region = regionOf(node.name) ?: continue
        if (!used.add(region.key)) continue
        others += markerOf(node, region, stripPrefix, selected = false)
    }

    return if (selected != null) others + selected else others
}

/**
 * 一颗标记的标签：**没选中的只写地区**（`香港`），选中的写节点全名。
 *
 * 一片节点铺到十几个地区时，全名会让地图变成一墙标签：`FnF · 香港 · 01` 比 `香港`
 * 宽三倍，而一颗点本来只回答"哪儿有节点"。选中的那颗才需要说清是哪一个。
 */
/**
 * 没有选中节点时的视角：所有点的中点。
 *
 * 不用「框住所有标记」那一套 —— 地图现在一次只看 70°，框住整个地球的结果是每个大洲
 * 只剩几十像素。中点至少保证打开这一页时眼前有东西，剩下的靠拖。
 */
internal fun overviewCenterOf(markers: List<MapMarker>): GeoPoint {
    if (markers.isEmpty()) return DefaultOverviewCenter

    val lon = markers.sumOf { it.point.lon.toDouble() } / markers.size
    val lat = markers.sumOf { it.point.lat.toDouble() } / markers.size
    return GeoPoint(lon.toFloat(), lat.toFloat())
}

/** 一个标记都没有时的视角：东亚。这类订阅的节点八成落在这儿。 */
private val DefaultOverviewCenter = GeoPoint(lon = 114f, lat = 26f)

private fun markerOf(
    node: ProxyNode,
    region: NodeRegion,
    stripPrefix: Boolean,
    selected: Boolean,
): MapMarker = MapMarker(
    name = node.name,
    label = if (selected) {
        if (stripPrefix) node.name.withoutNodePrefix() else node.name
    } else {
        region.label
    },
    point = region.point,
    delay = node.delay,
    selected = selected,
)

/**
 * 地区名：一张 key → 名字的表。
 *
 * 单独列在这里而不是塞进下面那两张表，是因为一条地区会在关键词表和代码表里各出现一次
 * （`香港` 与 `HK`），名字只该写一遍。
 *
 * **必须声明在那两张表之前**：Kotlin 的顶层属性按文件顺序初始化，写在后面的话建表时
 * 这里还是 `null`，类初始化会直接抛 `ExceptionInInitializerError`。
 */
private val RegionLabels: Map<String, String> = mapOf(
    "hk" to "香港",
    "mo" to "澳门",
    "tw" to "台湾",
    "jp" to "日本",
    "kr" to "韩国",
    "sg" to "新加坡",
    "my" to "马来",
    "id" to "印尼",
    "ph" to "菲律宾",
    "th" to "泰国",
    "vn" to "越南",
    "in" to "印度",
    "pk" to "巴基斯坦",
    "tr" to "土耳其",
    "il" to "以色列",
    "ae" to "阿联酋",
    "kz" to "哈萨克",
    "ru" to "俄罗斯",
    "ua" to "乌克兰",
    "de" to "德国",
    "fr" to "法国",
    "gb" to "英国",
    "nl" to "荷兰",
    "ie" to "爱尔兰",
    "se" to "瑞典",
    "ch" to "瑞士",
    "es" to "西班牙",
    "it" to "意大利",
    "pl" to "波兰",
    "fi" to "芬兰",
    "no" to "挪威",
    "us" to "美国",
    "ca" to "加拿大",
    "mx" to "墨西哥",
    "br" to "巴西",
    "ar" to "阿根廷",
    "cl" to "智利",
    "au" to "澳洲",
    "nz" to "新西兰",
    "za" to "南非",
    "eg" to "埃及",
    "sa" to "沙特",
)

/**
 * 关键词表：按长度从长到短排好，长的先匹配。
 *
 * 经纬度取的是该国最常落地的城市/中心，够把标记摆在大致的位置上 —— 这张图只有三百多 dp
 * 宽，一两百公里的差别不到两个像素。
 */
private val KeywordTable: List<Pair<String, NodeRegion>> = run {
    val entries: List<Pair<List<String>, NodeRegion>> = listOf(
        listOf("香港", "Hong Kong", "HongKong") to region("hk", 114.2f, 22.3f),
        listOf("澳门", "澳門", "Macau", "Macao") to region("mo", 113.6f, 22.2f),
        listOf("台湾", "台灣", "Taiwan", "台北") to region("tw", 121.0f, 23.7f),
        listOf("日本", "Japan", "东京", "東京", "大阪") to region("jp", 138.0f, 36.5f),
        listOf("韩国", "韓國", "Korea", "首尔", "首爾") to region("kr", 127.8f, 36.5f),
        listOf("新加坡", "Singapore") to region("sg", 103.8f, 1.4f),
        listOf("马来西亚", "馬來西亞", "Malaysia") to region("my", 101.7f, 3.1f),
        listOf("印度尼西亚", "印尼", "Indonesia", "雅加达") to region("id", 106.8f, -6.2f),
        listOf("菲律宾", "菲律賓", "Philippines", "马尼拉") to region("ph", 121.0f, 14.6f),
        listOf("泰国", "泰國", "Thailand", "曼谷") to region("th", 100.5f, 13.7f),
        listOf("越南", "Vietnam", "Viet Nam") to region("vn", 105.8f, 21.0f),
        listOf("印度", "India", "孟买") to region("in", 78.9f, 20.6f),
        listOf("巴基斯坦", "Pakistan") to region("pk", 73.0f, 33.7f),
        listOf("土耳其", "Turkey", "Türkiye", "伊斯坦布尔") to region("tr", 32.9f, 39.9f),
        listOf("以色列", "Israel") to region("il", 34.8f, 32.1f),
        listOf("阿联酋", "迪拜", "Dubai", "Emirates") to region("ae", 55.3f, 25.2f),
        listOf("哈萨克", "Kazakhstan") to region("kz", 71.0f, 51.0f),
        listOf("俄罗斯", "俄羅斯", "Russia", "莫斯科") to region("ru", 37.6f, 55.7f),
        listOf("乌克兰", "Ukraine") to region("ua", 30.5f, 50.4f),
        listOf("德国", "德國", "Germany", "法兰克福", "法蘭克福") to region("de", 13.4f, 52.5f),
        listOf("法国", "法國", "France", "巴黎") to region("fr", 2.3f, 48.9f),
        listOf("英国", "英國", "United Kingdom", "伦敦", "倫敦") to region("gb", -0.1f, 51.5f),
        listOf("荷兰", "荷蘭", "Netherlands", "阿姆斯特丹") to region("nl", 4.9f, 52.4f),
        listOf("爱尔兰", "Ireland", "都柏林") to region("ie", -6.3f, 53.4f),
        listOf("瑞典", "Sweden", "斯德哥尔摩") to region("se", 18.1f, 59.3f),
        listOf("瑞士", "Switzerland", "苏黎世") to region("ch", 8.5f, 47.4f),
        listOf("西班牙", "Spain", "马德里") to region("es", -3.7f, 40.4f),
        listOf("意大利", "Italy", "米兰") to region("it", 12.5f, 41.9f),
        listOf("波兰", "Poland", "华沙") to region("pl", 21.0f, 52.2f),
        listOf("芬兰", "Finland", "赫尔辛基") to region("fi", 24.9f, 60.2f),
        listOf("挪威", "Norway", "奥斯陆") to region("no", 10.7f, 59.9f),
        listOf("美国", "美國", "United States", "洛杉矶", "洛杉磯", "硅谷", "西雅图") to
            region("us", -100.0f, 38.0f),
        listOf("加拿大", "Canada", "多伦多", "蒙特利尔") to region("ca", -106.0f, 56.0f),
        listOf("墨西哥", "Mexico") to region("mx", -102.0f, 23.0f),
        listOf("巴西", "Brazil", "圣保罗") to region("br", -47.0f, -15.0f),
        listOf("阿根廷", "Argentina", "布宜诺斯艾利斯") to region("ar", -58.0f, -34.0f),
        listOf("智利", "Chile") to region("cl", -70.0f, -33.0f),
        listOf("澳大利亚", "澳洲", "Australia", "悉尼", "雪梨") to region("au", 134.0f, -25.0f),
        listOf("新西兰", "紐西蘭", "New Zealand", "奥克兰") to region("nz", 174.0f, -41.0f),
        listOf("南非", "South Africa", "约翰内斯堡") to region("za", 25.0f, -29.0f),
        listOf("埃及", "Egypt") to region("eg", 30.0f, 26.0f),
        listOf("沙特", "Saudi") to region("sa", 45.0f, 24.0f),
    )

    entries
        .flatMap { (keywords, region) -> keywords.map { it to region } }
        // 长的先看：否则「印度尼西亚」会被「印度」截胡。
        .sortedByDescending { (keyword, _) -> keyword.length }
}

/**
 * 两字母代码表。只认大写、且两侧不是字母 —— `JP-Tokyo` 命中，`Singapore` 里的 `in` 不命中。
 */
private val CodeTable: List<Pair<Regex, NodeRegion>> = listOf(
    "HK" to region("hk", 114.2f, 22.3f),
    "TW" to region("tw", 121.0f, 23.7f),
    "JP" to region("jp", 138.0f, 36.5f),
    "KR" to region("kr", 127.8f, 36.5f),
    "SG" to region("sg", 103.8f, 1.4f),
    "MY" to region("my", 101.7f, 3.1f),
    "ID" to region("id", 106.8f, -6.2f),
    "PH" to region("ph", 121.0f, 14.6f),
    "TH" to region("th", 100.5f, 13.7f),
    "VN" to region("vn", 105.8f, 21.0f),
    "IN" to region("in", 78.9f, 20.6f),
    "TR" to region("tr", 32.9f, 39.9f),
    "AE" to region("ae", 55.3f, 25.2f),
    "RU" to region("ru", 37.6f, 55.7f),
    "DE" to region("de", 13.4f, 52.5f),
    "FR" to region("fr", 2.3f, 48.9f),
    "UK" to region("gb", -0.1f, 51.5f),
    "NL" to region("nl", 4.9f, 52.4f),
    "SE" to region("se", 18.1f, 59.3f),
    "CH" to region("ch", 8.5f, 47.4f),
    "ES" to region("es", -3.7f, 40.4f),
    "IT" to region("it", 12.5f, 41.9f),
    "PL" to region("pl", 21.0f, 52.2f),
    "US" to region("us", -100.0f, 38.0f),
    "CA" to region("ca", -106.0f, 56.0f),
    "MX" to region("mx", -102.0f, 23.0f),
    "BR" to region("br", -47.0f, -15.0f),
    "AU" to region("au", 134.0f, -25.0f),
    "NZ" to region("nz", 174.0f, -41.0f),
    "ZA" to region("za", 25.0f, -29.0f),
)
    .map { (code, region) -> codePattern(code) to region }

private fun codePattern(code: String): Regex =
    Regex("(?<![A-Za-z])$code(?![A-Za-z])")

private fun region(key: String, lon: Float, lat: Float) =
    NodeRegion(key, label = RegionLabels.getValue(key), point = GeoPoint(lon, lat))


