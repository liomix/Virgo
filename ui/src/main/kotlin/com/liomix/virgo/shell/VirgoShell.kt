package com.liomix.virgo.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.liomix.virgo.component.LocalToast
import com.liomix.virgo.component.ToastHost
import com.liomix.virgo.component.rememberToastState
import com.liomix.virgo.designsystem.Motion
import com.liomix.virgo.feature.settings.theme.AppearanceScreen
import com.liomix.virgo.feature.settings.theme.TransparencyScreen
import com.liomix.virgo.navigation.SecondaryPage
import com.liomix.virgo.navigation.TopLevelPager

/**
 * 外壳：顶级页面 + 可能压在上面的一层二级页面。
 *
 * ## 为什么是这里而不是页面内部
 *
 * 二级页面必须**盖住底栏** —— 底栏是外壳画的，页面在自己那格里怎么排都盖不到它。
 * 所以「有没有二级页」这件事只能由外壳持有，页面只上报「我要开哪一个」。
 *
 * 二级页画在 [TopLevelPager] 之后，因此天然在上层；它也不在 Pager 的
 * `CompositionLocalProvider` 里，于是拿到的底栏占位是 0 —— 内容铺到底，正是二级页要的。
 *
 * ## 为什么不用导航库
 *
 * 只有一层、单向进出、没有深链。用 NavHost 要引入依赖、写路由字符串、再维护一张图，
 * 换来的是这份枚举本来就有的能力。等出现「二级页里再进三级页」，再换不迟。
 */
@Composable
fun VirgoShell() {
    // null = 停在顶级页面。二级页只有一个字段，没有栈，返回就是关掉。
    var page by rememberSaveable { mutableStateOf<SecondaryPage?>(null) }
    val toast = rememberToastState()

    CompositionLocalProvider(LocalToast provides toast) {
        Box(modifier = Modifier.fillMaxSize()) {
            TopLevelPager(onOpenSecondary = { page = it })

            AnimatedContent(
                targetState = page,
                modifier = Modifier.fillMaxSize(),
                // 淡入淡出而不是推挤：两者是上下层关系，不是并列关系，横移会暗示「可以滑回去」。
                transitionSpec = {
                    fadeIn(tween(Motion.Medium, easing = Motion.Standard)) togetherWith
                        fadeOut(tween(Motion.Fast))
                },
                label = "secondaryPage",
            ) { current ->
                if (current != null) SecondaryPageContent(current, onClose = { page = null })
            }

            // 轻提示画在最后：它要压在所有页面与二级页之上。它自己不接点击，
            // 所以不会挡住下面的操作。
            ToastHost(state = toast)
        }
    }

    // 注册在 Pager 之后：有二级页时返回键先关它，关完才轮到 Pager 回首页。
    BackHandler(enabled = page != null) { page = null }
}

/** 二级页清单 → 页面。加一个二级页时，[SecondaryPage] 与这里各补一行。 */
@Composable
private fun SecondaryPageContent(page: SecondaryPage, onClose: () -> Unit) {
    when (page) {
        SecondaryPage.Appearance -> AppearanceScreen(onBackClick = onClose)
        SecondaryPage.Transparency -> TransparencyScreen(onBackClick = onClose)
    }
}
