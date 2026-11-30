package com.liomix.virgo.data.store

import android.content.Context
import java.util.Calendar

/**
 * 今日用量：拿订阅的"已用"当累计器，记下当天第一次读数，两个相减。
 *
 * ## 为什么不是内核的流量统计
 *
 * 内核给的是"这次运行跑了多少"，进程一停就归零，跨不过重启、也跨不过隧道断开 ——
 * 拼不出"今天"。而订阅协议里的 `used` 是**机场那边**的累计值：它一直在涨，跨重启、
 * 跨设备（同一订阅在别的设备上用掉的也算），换天之后要算的正是这个增量。
 *
 * 代价是它只在**刷新订阅**时更新（机场的用量本来也不是实时的）。所以这个数是"截至上一次
 * 刷新，今天用了多少"，不是"此刻用了多少"。
 *
 * ## 为什么按订阅分开记
 *
 * 换一条订阅，`used` 是另一套计数，拿 A 的基线去减 B 的读数会得出一个负数或一个天文数字。
 */
class DailyUsage private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    /**
     * 记下一次读数，返回"今天用了多少"。跨天时把基线重置到这一次，返回 0。
     *
     * 幂等：同一份读数反复喂进来，结果不变（只有跨天那一次会写盘）。
     */
    fun todayUsed(subscriptionId: String, used: Long): Long {
        val today = todayKey()
        val dayKey = "day.$subscriptionId"
        val baseKey = "base.$subscriptionId"

        if (prefs.getString(dayKey, null) != today) {
            // 新的一天（或第一次见到这条订阅）：从这一次读数起算。
            //
            // 用 `commit` 而不是 `apply`：这一笔一天只写一次，但它一旦没落盘（进程被
            // force-stop，apply 的异步写就丢了），下次进来基线会被当成"今天第一次读到"，
            // 今日用量直接从 0 重新开始。
            prefs.edit()
                .putString(dayKey, today)
                .putLong(baseKey, used)
                .commit()
            return 0L
        }

        // 机场调小了 used（改套餐、重置周期提前）时不报负数。
        return (used - prefs.getLong(baseKey, 0L)).coerceAtLeast(0L)
    }

    /** 当天标识。用日历而不是 `SimpleDateFormat`：只要一个"哪天"，不必碰时区字符串。 */
    private fun todayKey(): String {
        val calendar = Calendar.getInstance()
        return "${calendar.get(Calendar.YEAR)}-${calendar.get(Calendar.DAY_OF_YEAR)}"
    }

    companion object {
        private const val PrefsName = "daily_usage"

        @Volatile
        private var instance: DailyUsage? = null

        fun instance(context: Context): DailyUsage =
            instance ?: synchronized(this) {
                instance ?: DailyUsage(context).also { instance = it }
            }
    }
}
