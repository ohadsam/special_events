package com.ohadsam.specialevents.ui.calendar

import android.content.Context
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.calendar.CalendarMark
import com.ohadsam.specialevents.calendar.MarkKind
import com.ohadsam.specialevents.calendar.TzeitMethod
import com.ohadsam.specialevents.calendar.ZmanimHolyTimes
import com.ohadsam.specialevents.location.Places
import java.time.format.DateTimeFormatter

/** The "fast from – to" line shown under a fast day in the calendar. */
object FastLines {
    fun forDay(context: Context, date: java.time.LocalDate, marks: List<CalendarMark>, placeId: String?, tzeit: TzeitMethod): String? {
        val fast = marks.firstOrNull { it.fast } ?: return null
        val place = Places.byId(placeId) ?: Places.JERUSALEM
        val holy = ZmanimHolyTimes(place, tzeit)
        val clock = DateTimeFormatter.ofPattern("HH:mm").withZone(place.zone)
        val end = holy.fastEnd(date)?.let(clock::format) ?: return null
        val start = if (fast.kind == MarkKind.TISHA_BAV) null else holy.fastStart(date)?.let(clock::format)
        return if (start != null) context.getString(R.string.times_fast, start, end) else context.getString(R.string.times_fast_tisha, end)
    }
}
