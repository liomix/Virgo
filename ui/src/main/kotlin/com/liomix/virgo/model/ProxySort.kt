package com.liomix.virgo.model

import com.liomix.virgo.data.model.ProxyNode
import java.text.Collator
import java.util.Locale

/**
 * 节点排序方式。属于 UI 侧的展示模型，与 `core.model.ProxySort` 一一对应。
 *
 * 「默认」不是「按名字」也不是「按延迟」，而是**配置里的顺序** —— 机场排的那个顺序
 * 通常按地区/倍率分组，是用户认得出的那一种，不能被我们重排掉。
 */
enum class ProxySort(val label: String) {
    Default("默认"),
    Name("名称"),
    Delay("延迟"),
}

/**
 * 按 [sort] 排一份节点。
 *
 * 原地返回（[Default]）而不是复制：列表本来就是不可变的，多复制一次只是每次重组多一次分配。
 *
 * 延迟排序把「没测过」排在最后 —— 它们不是「0ms」，是「不知道」，不该抢在最前面冒充最快的。
 * 同延迟（含同为未知）保持配置顺序：`sortedWith` 是稳定排序，这一点不需要额外写。
 */
internal fun List<ProxyNode>.sortedFor(sort: ProxySort): List<ProxyNode> = when (sort) {
    ProxySort.Default -> this
    ProxySort.Name -> sortedWith(NameOrder)
    ProxySort.Delay -> sortedWith(DelayOrder)
}

/**
 * 名称排序用中文排序规则，而不是 UTF-16 码点。
 *
 * 码点序会把所有英文名排在所有中文名前面，中文之间又按编码排 —— 用户看到的是一份
 * 「乱掉的名单」。Collator 按拼音排，`阿` 在 `波` 前面才是他期望的顺序。
 *
 * Collator 不是线程安全的，这里只在组合线程的 `combine` 里用，所以拿一个实例复用。
 */
private val ChineseCollator: Collator = Collator.getInstance(Locale.CHINA)

private val NameOrder: Comparator<ProxyNode> = Comparator { a, b ->
    ChineseCollator.compare(a.name, b.name)
}

/** 延迟升序；未知（`null` 或非正数）压到最后，同为未知的按名称。 */
private val DelayOrder: Comparator<ProxyNode> =
    compareBy<ProxyNode> { node -> node.delay?.takeIf { it > 0 } ?: Int.MAX_VALUE }
        .then(NameOrder)
