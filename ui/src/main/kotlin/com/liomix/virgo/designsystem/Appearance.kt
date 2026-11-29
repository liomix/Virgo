package com.liomix.virgo.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * 外观模式。
 *
 * 存的是**用户的意愿**，不是「此刻是不是深色」—— 跟随系统时，深色与否由系统说了算，
 * 用户的选择不能被系统的当前值覆盖掉，否则下次系统切回浅色，用户固定下来的深色就丢了。
 */
enum class ThemeMode { System, Light, Dark }

/**
 * 用户能调的三种外观：明暗、主题色相、两处玻璃的厚度。
 *
 * 全部挤在一份不可变值里而不是三个独立的开关，是因为它们由同一个持有者写、被同一棵树读：
 * 分开存就得分三次下发、三次重组，还会有「换了主题色但明暗还是旧的」那种中间态。
 *
 * 这里存的是**不透明度**（1 = 实心），不是界面上那个「透明度」：渲染只认 alpha，
 * 存 alpha 就不需要在每个消费点各反一次。滑块那一侧反一次，且只有那一处。
 */
@Immutable
data class Appearance(
    val mode: ThemeMode = ThemeMode.System,
    /** 主题色相，0..360。整套强调色由它算出来，见 [virgoColorScheme]。 */
    val hue: Float = DefaultHue,
    /** 卡片底色有多实。 */
    val cardAlpha: Float = DefaultCardAlpha,
    /** 悬浮底栏有多实。 */
    val barAlpha: Float = DefaultBarAlpha,
) {
    companion object {
        const val DefaultCardAlpha = 0.6f
        const val DefaultBarAlpha = 0.5f

        /**
         * 玻璃最薄的一档。
         *
         * 再往下就不该叫「透明」了：一块 10% 的卡片底和背景糊在一起，上面的文字像是
         * 直接浮在页面底色上，读者只会以为这里少画了一个容器。
         */
        const val MinAlpha = 0.2f

        /** 滑块的上限（按透明度算）：[MinAlpha] 对应的那一端。 */
        const val MaxTransparency = 1f - MinAlpha

        /** 只存用户真正改过的那四个字段；其余都是默认值，不必进 Bundle。 */
        val Saver: Saver<Appearance, Any> = listSaver(
            save = { listOf(it.mode.name, it.hue, it.cardAlpha, it.barAlpha) },
            restore = {
                Appearance(
                    mode = ThemeMode.valueOf(it[0] as String),
                    hue = it[1] as Float,
                    cardAlpha = it[2] as Float,
                    barAlpha = it[3] as Float,
                )
            },
        )
    }
}

/**
 * 外观状态 + 改外观的入口，由 `VirgoApp` 下发。
 *
 * 页面只读取与提交，不保存：换外观要重绘整棵树，持有者必须在 [VirgoTheme] **之上**
 * （见 `VirgoApp`），挂在某个页面或 ViewModel 里，页面退出后就没人记得这个选择了。
 *
 * ## 为什么值要「读出来」而不是「存下来」
 *
 * 这个对象必须**永不重建**，所以它不能持有某一次的值快照，只能持有一个读法：
 * 每次取值都去问真正的持有者。
 *
 * 这不是洁癖。手势是这样工作的：组合时把闭包交给 `pointerInput`，之后整段生命周期里
 * 用的都是**那一个**闭包。若它捕获的是一份值快照，那么「先拖色相、再拖滑块」时，
 * 滑块用的还是拖色相之前的那份外观 —— 算出来把色相一并写回旧值，看起来就是
 * 「动了一根，所有进度都跳了」。读法闭包没有快照，什么时候调用都是当前值。
 *
 * 顺带的好处：对象身份稳定，`LocalAppearance` 就不会因为「每次改都换新实例」
 * 而把整棵树的重组点搬到消费者身上 —— 谁读了哪个字段，谁才重组。
 *
 * 默认值是一个空实现，所以页面在 `@Preview` 里不需要任何宿主。
 */
@Stable
class AppearanceState(
    private val read: () -> Appearance,
    private val onChange: (Appearance) -> Unit,
) {
    val appearance: Appearance get() = read()

    fun update(transform: (Appearance) -> Appearance) {
        val current = appearance
        val next = transform(current)
        if (next != current) onChange(next)
    }
}

val LocalAppearance = staticCompositionLocalOf { AppearanceState(read = { Appearance() }, onChange = {}) }
