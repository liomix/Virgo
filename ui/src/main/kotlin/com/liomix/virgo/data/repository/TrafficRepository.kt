package com.liomix.virgo.data.repository

import android.content.Context
import android.net.Uri
import com.liomix.virgo.common.constants.Authorities
import com.liomix.virgo.data.model.TrafficSpeed
import com.liomix.virgo.service.StatusProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * 实时速率：每秒问一次后台进程。
 *
 * ## 为什么是轮询，而不是让内核推
 *
 * 速率是一个"每秒刷新"的量，推到 UI 侧也只能每秒改一次 —— 轮询与推送的信息量完全一样，
 * 而轮询不需要新增广播、连接、重连这些状态机。问的是一条 `ContentProvider.call`
 * （同步 binder，微秒级），比一次跨进程广播还便宜。
 *
 * 代价是**只有有人收集时才问**：`stream()` 是个冷流，页面走了收集就取消，不会在后台空转。
 *
 * ## 问的是谁
 *
 * `:background` 进程里的 `StatusProvider`，它守着跑在同一个进程里的内核。UI 进程碰不到
 * `Clash`（那是 native 库，只在服务进程里初始化），所以这一步跨进程是必须的。
 */
class TrafficRepository private constructor(context: Context) {

    private val appContext = context.applicationContext

    /**
     * 每秒一发。隧道没起时后台返回 `null`，这里给 [TrafficSpeed.Idle] ——
     * 界面不必区分"没跑"和"读不到"。
     */
    fun stream(): Flow<TrafficSpeed> = flow {
        while (true) {
            emit(read())
            delay(PollIntervalMs)
        }
    }.flowOn(Dispatchers.IO)

    private fun read(): TrafficSpeed {
        val bundle = runCatching {
            appContext.contentResolver.call(
                Uri.Builder()
                    .scheme("content")
                    .authority(Authorities.STATUS_PROVIDER)
                    .build(),
                StatusProvider.METHOD_TRAFFIC,
                null,
                null,
            )
        }.getOrNull() ?: return TrafficSpeed.Idle

        return TrafficSpeed(
            upload = bundle.getLong(StatusProvider.KEY_UPLOAD),
            download = bundle.getLong(StatusProvider.KEY_DOWNLOAD),
        )
    }

    companion object {
        /** 轮询间隔：与"每秒刷新"的读数同频，再快就只是让数字抖。 */
        private const val PollIntervalMs = 1_000L

        @Volatile
        private var instance: TrafficRepository? = null

        fun instance(context: Context): TrafficRepository =
            instance ?: synchronized(this) {
                instance ?: TrafficRepository(context).also { instance = it }
            }
    }
}
