package com.liomix.virgo.util

import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.liomix.virgo.common.compat.startForegroundServiceCompat
import com.liomix.virgo.common.constants.Intents
import com.liomix.virgo.common.util.intent
import com.liomix.virgo.design.store.UiStore
import com.liomix.virgo.service.ClashService
import com.liomix.virgo.service.TunService
import com.liomix.virgo.service.util.sendBroadcastSelf

fun Context.startClashService(): Intent? {
    val startTun = UiStore(this).enableVpn

    if (startTun) {
        val vpnRequest = VpnService.prepare(this)
        if (vpnRequest != null)
            return vpnRequest

        startForegroundServiceCompat(TunService::class.intent)
    } else {
        startForegroundServiceCompat(ClashService::class.intent)
    }

    return null
}

fun Context.stopClashService() {
    sendBroadcastSelf(Intent(Intents.ACTION_CLASH_REQUEST_STOP))
}