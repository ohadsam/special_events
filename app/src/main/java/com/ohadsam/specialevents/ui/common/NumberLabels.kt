package com.ohadsam.specialevents.ui.common

import android.content.Context
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.ItemKind
import com.ohadsam.specialevents.domain.UpcomingItem

/** "Age 34" / "12 years of marriage" / "9 years since passing" for places without Compose (widgets, notifications), or null. */
fun numberLabel(context: Context, item: UpcomingItem): String? {
    val n = item.number ?: return null
    if (item.kind != ItemKind.OCCURRENCE) return null
    return when (item.event.type) {
        EventType.BIRTHDAY -> context.getString(R.string.number_age, n)
        EventType.ANNIVERSARY -> context.getString(R.string.number_anniversary, n)
        EventType.YAHRZEIT -> if (n == 1) context.getString(R.string.number_yahrzeit_first) else context.getString(R.string.number_yahrzeit, n)
        else -> null
    }
}
