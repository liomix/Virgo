package com.liomix.virgo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.shell.AppShell

/**
 * 单 Activity 宿主。整个应用只有这一个 Activity，页面由 Navigation 3 管理。
 *
 * 现阶段不接服务层：所有页面数据都是本地状态，用于验证设计与骨架。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            VirgoTheme {
                AppShell()
            }
        }
    }
}
