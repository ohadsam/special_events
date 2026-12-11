package com.ohadsam.specialevents.ui.calendar

import android.content.Context
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.calendar.CalendarMark
import com.ohadsam.specialevents.calendar.CityTimes
import com.ohadsam.specialevents.calendar.Holidays
import com.ohadsam.specialevents.calendar.JewishCalendar
import com.ohadsam.specialevents.calendar.MarkKind
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.domain.CalendarData
import com.ohadsam.specialevents.location.Places
import java.time.LocalDate

/** The time lines under a day in the calendar: Shabbat and Yom Tov entry/exit and fast start/end, for each city chosen in settings. */
object DayTimes {
    fun forDay(context: Context, date: LocalDate, marks: List<CalendarMark>, settings: AppSettings): List<String> {
        val shabbat = CalendarData.isShabbat(date)
        val yomTov = !shabbat && Holidays.isYomTov(date, settings.inIsrael)
        val fast = marks.firstOrNull { it.fast }
        if (!shabbat && !yomTov && fast == null) return emptyList()
        val places = settings.timesPlaceIds.mapNotNull(Places::byId).ifEmpty { listOf(Places.byId(settings.placeId) ?: Places.JERUSALEM) }
        val cities = CityTimes(places, settings.tzeit)
        val out = ArrayList<String>()
        if (shabbat) {
            cities.candles(date.minusDays(1))?.let { out += context.getString(R.string.times_candles, it) }
            cities.nightfall(date)?.let { out += context.getString(R.string.times_nightfall, it) }
        }
        if (yomTov) {
            if (!Holidays.isHolyDay(date.minusDays(1), settings.inIsrael)) cities.candles(date.minusDays(1))?.let { out += context.getString(R.string.times_holy_in, it) }
            if (!Holidays.isHolyDay(date.plusDays(1), settings.inIsrael)) cities.nightfall(date)?.let { out += context.getString(R.string.times_holy_out, it) }
        }
        if (fast != null) {
            val end = cities.fastEnd(date)
            if (end != null) {
                val start = if (fast.kind == MarkKind.TISHA_BAV) null else cities.fastStart(date)
                out += if (start != null) context.getString(R.string.times_fast_from, start) else context.getString(R.string.times_fast_tisha_note)
                out += context.getString(R.string.times_fast_to, end)
            }
        }
        return out
    }

    /** What the morning summary adds for [date]: fast start/end, tonight's candle lighting on an eve, and the exit time on a holy day. */
    fun forSummary(context: Context, date: LocalDate, settings: AppSettings): List<String> {
        val places = settings.timesPlaceIds.mapNotNull(Places::byId).ifEmpty { listOf(Places.byId(settings.placeId) ?: Places.JERUSALEM) }
        val cities = CityTimes(places, settings.tzeit)
        val out = ArrayList<String>()
        val holy = Holidays.isHolyDay(date, settings.inIsrael)
        val nextHoly = Holidays.isHolyDay(date.plusDays(1), settings.inIsrael)
        if (!holy && nextHoly) cities.candles(date)?.let { out += context.getString(R.string.times_candles, it) }
        if (holy && !nextHoly) cities.nightfall(date)?.let { out += context.getString(R.string.times_nightfall, it) }
        // The fast lines come from the same code as the calendar day (Shabbat/Yom Tov lines are skipped above, so only a fast remains).
        if (!holy) out += forDay(context, date, JewishCalendar.marksOn(date, settings.inIsrael), settings)
        return out
    }
}
