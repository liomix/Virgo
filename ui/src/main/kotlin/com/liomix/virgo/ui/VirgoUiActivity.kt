package com.liomix.virgo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.liomix.virgo.designsystem.VirgoTheme
import com.liomix.virgo.navigation.TopLevelPager

/**
 * 新 UI 的宿主 Activity。
 *
 * 单独成一个入口，是为了让新旧界面在同一个 APK 里并存：
 * 老界面继续走 `com.liomix.virgo.MainActivity`，新界面从这里进；
 * 等新 UI 接完服务层再切主入口、删掉旧实现。
 */
class VirgoUiActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            VirgoTheme {
                TopLevelPager()
            }
        }
    }
}
