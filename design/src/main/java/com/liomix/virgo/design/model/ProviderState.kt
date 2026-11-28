package com.liomix.virgo.design.model

import androidx.databinding.BaseObservable
import androidx.databinding.Bindable
import com.liomix.virgo.core.model.Provider
import com.liomix.virgo.design.BR

class ProviderState(
    val provider: Provider,
    updatedAt: Long,
    updating: Boolean,
) : BaseObservable() {
    var updatedAt: Long = updatedAt
        @Bindable get
        set(value) {
            field = value

            notifyPropertyChanged(BR.updatedAt)
        }

    var updating: Boolean = updating
        @Bindable get
        set(value) {
            field = value

            notifyPropertyChanged(BR.updating)
        }
}