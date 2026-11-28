package com.liomix.virgo.design.util

import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import com.liomix.virgo.common.compat.foreground
import com.liomix.virgo.design.model.AppInfo

fun PackageInfo.toAppInfo(pm: PackageManager): AppInfo {
    return AppInfo(
        packageName = packageName,
        icon = applicationInfo!!.loadIcon(pm).foreground(),
        label = applicationInfo!!.loadLabel(pm).toString(),
        installTime = firstInstallTime,
        updateDate = lastUpdateTime,
    )
}
