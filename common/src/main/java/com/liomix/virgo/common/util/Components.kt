package com.liomix.virgo.common.util

import android.content.ComponentName
import android.content.Intent
import com.liomix.virgo.common.Global
import kotlin.reflect.KClass

val KClass<*>.componentName: ComponentName
    get() = ComponentName(Global.application.packageName, this.java.name)

val KClass<*>.intent: Intent
    get() = Intent(Global.application, this.java)