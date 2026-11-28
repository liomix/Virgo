package com.liomix.virgo

import android.content.pm.PackageManager
import com.liomix.virgo.common.compat.getDrawableCompat
import com.liomix.virgo.common.constants.Metadata
import com.liomix.virgo.core.Clash
import com.liomix.virgo.design.OverrideSettingsDesign
import com.liomix.virgo.design.model.AppInfo
import com.liomix.virgo.design.util.toAppInfo
import com.liomix.virgo.service.store.ServiceStore
import com.liomix.virgo.util.withClash
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext

class OverrideSettingsActivity : BaseActivity<OverrideSettingsDesign>() {
    override suspend fun main() {
        val configuration = withClash { queryOverride(Clash.OverrideSlot.Persist) }
        val service = ServiceStore(this)

        defer {
            withClash {
                patchOverride(Clash.OverrideSlot.Persist, configuration)
            }
        }

        val design = OverrideSettingsDesign(
            this,
            configuration
        )

        setContentDesign(design)

        while (isActive) {
            select<Unit> {
                events.onReceive {

                }
                design.requests.onReceive {
                    when (it) {
                        OverrideSettingsDesign.Request.ResetOverride -> {
                            if (design.requestResetConfirm()) {
                                defer {
                                    withClash {
                                        clearOverride(Clash.OverrideSlot.Persist)
                                    }
                                }

                                finish()
                            }
                        }
                    }
                }
            }
        }
    }
}