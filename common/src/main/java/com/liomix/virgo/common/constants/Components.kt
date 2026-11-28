package com.liomix.virgo.common.constants

import android.content.ComponentName
import com.liomix.virgo.common.util.packageName

object Components {
    private const val componentsPackageName = "com.liomix.virgo"

    val MAIN_ACTIVITY = ComponentName(packageName, "$componentsPackageName.MainActivity")
    val PROPERTIES_ACTIVITY = ComponentName(packageName, "$componentsPackageName.PropertiesActivity")
}