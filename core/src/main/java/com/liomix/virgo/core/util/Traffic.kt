package com.liomix.virgo.core.util

import com.liomix.virgo.core.model.Traffic

/**
 * 上行字节数（已经按高两位的单位还原成字节）。
 *
 * 网关把速率压在 32 位里：高两位是单位（0=B、1=KB、2=MB、3=GB），低 30 位是数值。
 * 界面要做的是"每秒多少字节"，所以这里给的是还原后的数，而不是那句人话。
 */
fun Traffic.uploadBytes(): Long = scaleTraffic(this ushr 32)

/** 下行字节数。同上。 */
fun Traffic.downloadBytes(): Long = scaleTraffic(this and 0xFFFFFFFF)

fun Traffic.trafficUpload(): String {
    return trafficString(scaleTraffic(this ushr 32))
}

fun Traffic.trafficDownload(): String {
    return trafficString(scaleTraffic(this and 0xFFFFFFFF))
}

fun Traffic.trafficTotal(): String {
    val upload = scaleTraffic(this ushr 32)
    val download = scaleTraffic(this and 0xFFFFFFFF)

    return trafficString(upload + download)
}

private fun trafficString(scaled: Long): String {
    return when {
        scaled > 1024 * 1024 * 1024 * 100L -> {
            val data = scaled / 1024 / 1024 / 1024

            String.format("%.2f GiB", data.toFloat() / 100)
        }
        scaled > 1024 * 1024 * 100L -> {
            val data = scaled / 1024 / 1024

            String.format("%.2f MiB", data.toFloat() / 100)
        }
        scaled > 1024 * 100L -> {
            val data = scaled / 1024

            String.format("%.2f KiB", data.toFloat() / 100)
        }
        else -> {
            "$scaled Bytes"
        }
    }
}

private fun scaleTraffic(value: Long): Long {
    val type = (value ushr 30) and 0x3
    val data = value and 0x3FFFFFFF

    return when (type) {
        0L -> data
        1L -> data * 1024
        2L -> data * 1024 * 1024
        3L -> data * 1024 * 1024 * 1024
        else -> throw IllegalArgumentException("invalid value type")
    }
}