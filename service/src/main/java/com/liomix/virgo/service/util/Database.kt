package com.liomix.virgo.service.util

import com.liomix.virgo.service.data.ImportedDao
import com.liomix.virgo.service.data.PendingDao
import java.util.*

suspend fun generateProfileUUID(): UUID {
    var result = UUID.randomUUID()

    while (ImportedDao().exists(result) || PendingDao().exists(result)) {
        result = UUID.randomUUID()
    }

    return result
}
