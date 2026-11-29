package com.liomix.virgo.data.config

import com.liomix.virgo.data.model.ProxyNode
import java.util.Locale

/**
 * 从 Clash 配置里抠出 `proxies:` 那一段。
 *
 * ## 为什么自己写，而不是引一个 YAML 库
 *
 * 要的只有一件事：**节点列表的名字与地址**。为一件事引一整套 YAML 解析（含锚点、标签、
 * 多文档），代价是 APK 多一兆、和内核那份 YAML 语义永远不完全一致。这里只认 Clash 配置
 * 里真实会出现的那两种写法：
 *
 * ```yaml
 * proxies:
 *   - name: "🇭🇰 香港 01"
 *     type: ss
 *     server: hk1.example.com
 *     port: 443
 * ```
 *
 * ```yaml
 * proxies:
 *   - {name: "🇭🇰 香港 01", type: ss, server: hk1.example.com, port: 443}
 * ```
 *
 * 其余字段（cipher、ws-opts、plugin-opts…）一律跳过：它们是内核的事，界面不显示也用不到。
 * 识别靠缩进 —— 只收**条目这一层**的键，`ws-opts:` 下面的 `path:` 不会被当成节点的键。
 *
 * ## 边界
 *
 * - 只看**顶格**的 `proxies:`：`proxy-groups` 里也有 `proxies:`（组员列表），那不是节点清单。
 * - 引号内的 `#` 不算注释；引号内的逗号也不当分隔符（节点名里带这些字符很常见）。
 * - 不支持锚点/别名。真实机场配置几乎不用；真遇到时退回"配置里没有可用的节点"，
 *   而不是拿半份错的数据去画界面。
 */
internal object ClashConfigParser {

    /** 配置里所有节点；找不到 `proxies:` 或列表为空时返回空表。 */
    fun parseProxies(yaml: String): List<ProxyNode> {
        val lines = yaml.lineSequence().toList()
        val start = lines.indexOfFirst { it.isTopLevelKey("proxies") }
        if (start < 0) return emptyList()

        // 流式写法：proxies: [{...}, {...}]，可能跨行。
        val inline = lines[start].substringAfter(':').trim()
        if (inline.startsWith("[")) {
            val body = collectFlowBody(lines, start, inline)
            return splitTopLevel(body, ',')
                .mapNotNull { part -> part.trim().takeIf { it.startsWith("{") } }
                .map(::parseFlowMap)
                .map(::toNode)
                .filter { it.name.isNotBlank() }
        }

        val nodes = mutableListOf<ProxyNode>()
        var fields: MutableMap<String, String>? = null
        // 条目自己那一层的缩进，靠第一条续行测出来：`- name:` 前面有几个空格由作者决定。
        var fieldIndent = -1

        for (index in start + 1 until lines.size) {
            val raw = lines[index]
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue

            val indent = raw.indentOf()
            // 顶格又不是列表项 —— 下一个顶层键，这一段结束了。
            if (indent == 0 && !trimmed.startsWith("-")) break

            if (trimmed.startsWith("-")) {
                fields?.let { nodes += toNode(it) }
                fieldIndent = -1
                fields = null

                val rest = trimmed.substring(1).trim()
                when {
                    rest.startsWith("{") -> nodes += toNode(parseFlowMap(rest))
                    rest.isEmpty() -> fields = mutableMapOf()
                    else -> fields = mutableMapOf<String, String>().apply {
                        parsePair(rest)?.let { put(it.first, it.second) }
                    }
                }
                continue
            }

            val current = fields ?: continue
            val pair = parsePair(trimmed) ?: continue
            if (fieldIndent < 0) fieldIndent = indent
            if (indent == fieldIndent) current[pair.first] = pair.second
        }

        fields?.let { nodes += toNode(it) }
        return nodes.filter { it.name.isNotBlank() }
    }

    /** 顶格的 `key:`，且不是注释、不是别的键的前缀（`proxies-xxx:`）。 */
    private fun String.isTopLevelKey(key: String): Boolean {
        if (indentOf() != 0) return false
        val trimmed = trim()
        if (!trimmed.startsWith(key)) return false
        val rest = trimmed.removePrefix(key).trimStart()
        return rest.startsWith(":")
    }

    /**
     * 把 `proxies: [ ... ]` 拼成一段完整的文本（方括号配平为止）。
     *
     * 配平要跨行数：一个流式列表可能写十几行，也可能整个配置只有这一行。
     */
    private fun collectFlowBody(lines: List<String>, start: Int, first: String): String {
        val builder = StringBuilder(first)
        var index = start
        while (!builder.isBalanced() && index + 1 < lines.size) {
            index++
            builder.append('\n').append(lines[index])
        }
        return builder.toString().trim().removePrefix("[").removeSuffix("]")
    }

    /** 括号与引号配平？流式列表的结束位置靠它判断。 */
    private fun CharSequence.isBalanced(): Boolean {
        var depth = 0
        var quote = ' '
        forEach { char ->
            if (quote != ' ') {
                if (char == quote) quote = ' '
                return@forEach
            }
            when (char) {
                '"', '\'' -> quote = char
                '{', '[' -> depth++
                '}', ']' -> {
                    depth--
                    if (depth < 0) return false
                }
            }
        }
        return depth == 0
    }

    /** `- name: x` / `type: ss` → 一对键值。不是 `key: value` 形状就返回 `null`。 */
    private fun parsePair(text: String): Pair<String, String>? {
        val colon = text.indexOf(':')
        if (colon <= 0) return null
        val key = text.substring(0, colon).trim()
        if (key.isEmpty() || key.any { !it.isLetterOrDigit() && it != '_' && it != '-' }) return null
        val value = unquote(stripComment(text.substring(colon + 1).trim())).trim()
        return key to value
    }

    /** `{name: a, type: ss}` → 键值表。值是嵌套对象时原样跳过（用不到）。 */
    private fun parseFlowMap(text: String): Map<String, String> {
        val body = text.trim().removePrefix("{").removeSuffix("}")
        val fields = mutableMapOf<String, String>()
        splitTopLevel(body, ',').forEach { part ->
            parsePair(part.trim())?.let { (key, value) -> fields[key] = value }
        }
        return fields
    }

    /** 按分隔符切，但跳过引号内与括号内的分隔符。 */
    private fun splitTopLevel(text: String, separator: Char): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        var quote = ' '
        var start = 0
        text.forEachIndexed { index, char ->
            if (quote != ' ') {
                if (char == quote) quote = ' '
                return@forEachIndexed
            }
            when (char) {
                '"', '\'' -> quote = char
                '{', '[' -> depth++
                '}', ']' -> depth--
                separator -> if (depth == 0) {
                    parts += text.substring(start, index)
                    start = index + 1
                }
            }
        }
        if (start < text.length) parts += text.substring(start)
        return parts
    }

    /** 去掉行尾注释：只有引号外、且前面是空白的 `#` 才算注释（节点名里带 `#` 很常见）。 */
    private fun stripComment(text: String): String {
        var quote = ' '
        text.forEachIndexed { index, char ->
            if (quote != ' ') {
                if (char == quote) quote = ' '
                return@forEachIndexed
            }
            when (char) {
                '"', '\'' -> quote = char
                '#' -> if (index == 0 || text[index - 1].isWhitespace()) {
                    return text.substring(0, index)
                }
            }
        }
        return text
    }

    /** 去掉包裹的引号。单引号里 `''` 表示一个 `'`，双引号里 `\"` 表示一个 `"`。 */
    private fun unquote(text: String): String {
        if (text.length < 2) return text
        val quote = text.first()
        if (quote != text.last() || (quote != '"' && quote != '\'')) return text
        val body = text.substring(1, text.length - 1)
        return if (quote == '"') {
            body.replace("\\\"", "\"").replace("\\\\", "\\")
        } else {
            body.replace("''", "'")
        }
    }

    private fun String.indentOf(): Int {
        var index = 0
        while (index < length && this[index] == ' ') index++
        return index
    }

    private fun toNode(fields: Map<String, String>): ProxyNode {
        val type = fields["type"].orEmpty().trim()

        // 卡片第二行那几个小标签。只收"配置里确实写了"的：`udp: true` 才敢写 UDP，
        // 没写就是不知道，不猜 —— 猜错会让人以为某个节点支持 UDP 而实际不支持。
        val tags = buildList {
            if (type.isNotEmpty()) add(type.uppercase(Locale.US))
            if (fields["udp"].equals("true", ignoreCase = true)) add("UDP")
            if (fields["xudp"].equals("true", ignoreCase = true)) add("XUDP")
            fields["network"]
                ?.trim()
                ?.takeIf { it.isNotEmpty() && !it.equals("tcp", ignoreCase = true) }
                ?.let { add(it.uppercase(Locale.US)) }
        }.distinct().take(MaxTags)

        return ProxyNode(
            name = fields["name"].orEmpty().trim(),
            type = type,
            server = fields["server"].orEmpty().trim(),
            port = fields["port"]?.toIntOrNull() ?: 0,
            tags = tags,
        )
    }

    /** 第二行标签的上限：再多就挤成一条，也超出了"一眼认得出"的信息量。 */
    private const val MaxTags = 3
}
