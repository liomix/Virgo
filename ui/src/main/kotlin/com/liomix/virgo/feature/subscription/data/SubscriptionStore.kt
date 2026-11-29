package com.liomix.virgo.feature.subscription.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 订阅列表的落盘：一个 JSON 文件，读一次写一次。
 *
 * ## 为什么是文件而不是数据库
 *
 * 这里存的是一个**有序的短列表**（几十条顶天），全部要一次性读进内存、顺序本身还是用户
 * 拖出来的结果。数据库的价值在查询与部分更新，这两样这里都不需要；一个 JSON 文件
 * 反而让「顺序」天然成立（数组的顺序就是显示的顺序）。
 *
 * 写入走「先写临时文件再改名」：直接覆盖原文件时，进程在写一半被杀会留下一个残缺的
 * JSON，下次启动整个列表就没了。改名是原子的，最坏情况是这一次没写进去、上一次的还在。
 */
internal class SubscriptionStore(context: Context) {

    private val file = File(context.filesDir, FileName)

    fun load(): List<Subscription> = runCatching {
        if (!file.exists()) return emptyList()
        val array = JSONArray(file.readText())
        buildList(array.length()) {
            for (index in 0 until array.length()) {
                array.optJSONObject(index)?.toSubscription()?.let(::add)
            }
        }
    }.getOrDefault(emptyList())

    fun save(items: List<Subscription>) {
        runCatching {
            val array = JSONArray()
            items.forEach { array.put(it.toJson()) }
            val temp = File(file.parentFile, "$FileName.tmp")
            temp.writeText(array.toString())
            if (!temp.renameTo(file)) {
                // 改名失败（个别 ROM 上跨挂载点）就退回直接写：至少这一次能存下去。
                file.writeText(array.toString())
                temp.delete()
            }
        }
    }

    private fun Subscription.toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("url", url)
        put("source", source.name)
        put("addedAt", addedAt)
        put("updatedAt", updatedAt)
        put("autoUpdateHours", autoUpdateHours)
        userAgent?.let { put("userAgent", it) }
        error?.let { put("error", it) }
        traffic?.let {
            put("used", it.used)
            put("total", it.total)
            put("expireAt", it.expireAt)
        }
    }

    private fun JSONObject.toSubscription(): Subscription? {
        val id = optString("id").takeIf { it.isNotEmpty() } ?: return null
        val url = optString("url").takeIf { it.isNotEmpty() } ?: return null
        return Subscription(
            id = id,
            name = optString("name"),
            url = url,
            source = runCatching { Subscription.Source.valueOf(optString("source")) }
                .getOrDefault(Subscription.Source.Url),
            addedAt = optLong("addedAt"),
            updatedAt = optLong("updatedAt"),
            // 老版本没有这两个字段：缺 autoUpdate 是「从不」，缺 UA 是「用默认 UA」，都不用迁移。
            autoUpdateHours = optInt("autoUpdateHours", 0),
            userAgent = optString("userAgent").takeIf { it.isNotEmpty() },
            error = optString("error").takeIf { it.isNotEmpty() },
            traffic = if (has("total")) {
                Traffic(
                    used = optLong("used"),
                    total = optLong("total"),
                    expireAt = optLong("expireAt"),
                )
            } else {
                null
            },
        )
    }

    private companion object {
        const val FileName = "subscriptions.json"
    }
}
