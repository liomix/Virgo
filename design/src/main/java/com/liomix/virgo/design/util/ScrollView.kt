package com.liomix.virgo.design.util

import com.liomix.virgo.design.view.ObservableScrollView

val ObservableScrollView.isTop: Boolean
    get() = scrollX == 0 && scrollY == 0
