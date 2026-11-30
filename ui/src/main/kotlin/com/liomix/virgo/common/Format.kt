package com.liomix.virgo.common

import java.net.URI
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 界面上反复要用的几种「把值变成字」。
 *
 * 放在 common 而不是某个页面里：同一个字节数在订阅卡上写 `92.3GB`，在以后的代理页、
 * 流量详情里也必须写 `92.3GB` —— 一旦各页自己抄一份，先漂移的是小数位，然后是单位。
 *
 * 这些函数都是纯的、不读全局状态（除了 [relativeTime] 读当前时刻），方便直接测。
 */

/**
 * 字节 → 人类可读。
 *
 * 整数不带小数点：`200 GB` 比 `200.0 GB` 干净。小数默认留一位 —— 列表里差 0.1GB
 * 对用户没有意义，多一位只是噪音。
 *
 * @param decimals 小数位数。默认 1；首页的用量卡传 2 —— 那里是"看着它减下去"的数，
 *   107GB 的余量下，一位小数意味着要跑掉 100MB 才动一格，看起来就像根本没在变。
 */
internal fun formatBytes(bytes: Long, decimals: Int = 1): String {
    if (bytes <= 0L) return "0B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB", "PB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024 && unit < units.lastIndex) {
        value /= 1024
        unit++
    }
    val factor = if (decimals.coerceIn(0, 3) == 0) 1.0 else Math.pow(10.0, decimals.coerceIn(0, 3).toDouble())
    val rounded = kotlin.math.round(value * factor) / factor
    return if (rounded % 1.0 == 0.0) {
        "${rounded.toLong()}${units[unit]}"
    } else {
        String.format(Locale.US, "%.${decimals.coerceIn(1, 3)}f%s", rounded, units[unit])
    }
}

/** 秒级时间戳 → `2027-01-15`。界面上的到期日只到天，带时分只是噪音。 */
internal fun formatDate(epochSeconds: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(epochSeconds * 1000L))

/**
 * 毫秒时间戳 → 「刚刚 / 12 分钟前 / 2 小时前 / 3 天前」。
 *
 * 一个月以上直接给日期：`45 天前` 要用户自己换算成大概几月，不如把日期写出来。
 *
 * @param at 0 表示从没成功过，如实说，不要伪装成「很久以前」
 */
internal fun relativeTime(at: Long): String {
    if (at <= 0L) return "还没更新"
    val minutes = (System.currentTimeMillis() - at) / 60_000L
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "$minutes 分钟前"
        minutes < 60 * 24 -> "${minutes / 60} 小时前"
        minutes < 60 * 24 * 30 -> "${minutes / (60 * 24)} 天前"
        else -> formatDate(at / 1000L)
    }
}

/**
 * 订阅地址 → 主机名。
 *
 * 卡片上放完整地址会挤掉别的信息，而用户认出「这是哪家」靠的就是域名。
 * 本地文件没有主机名，就明说它是本地文件。
 *
 * 解析失败返回 `null`：地址可能是用户手输的乱七八糟的东西，卡片不该因此崩掉。
 */
internal fun hostOf(url: String): String? = when {
    url.startsWith("content://") -> "本地文件"
    else -> runCatching { URI(url).host }.getOrNull()?.takeIf { it.isNotEmpty() }
}

/**
 * 去掉节点名里第一个中文字符之前的所有字符。
 *
 * 机场的节点名几乎都是"国旗 + 机场缩写 + 中文"：`🇭🇰 FnF · 香港 01`、`[IX] 日本 02`。
 * 真正区分节点的是那段中文（地区），前面的全是各家自己的标记 —— 显示时砍掉，
 * 名字才对齐、才扫得快。
 *
 * 三条边界：
 * - 第一个字符就是中文 → 原样返回（没有前缀可去）；
 * - 整串没有中文 → 原样返回。**不猜**：把 `HK-01` 砍成 `01`、或把整串砍没，都比留着前缀糟；
 * - 去完之后是空的（中文后面只有空白）→ 退回原串，宁可多显示几个字符，也不显示一个空名字。
 */
internal fun String.withoutNodePrefix(): String {
    val start = indexOfFirst { it in '\u4E00'..'\u9FFF' }
    if (start <= 0) return this

    return substring(start).trim().ifEmpty { this }
}
