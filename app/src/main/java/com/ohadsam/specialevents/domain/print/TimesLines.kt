package com.ohadsam.specialevents.domain.print

import com.ohadsam.specialevents.calendar.CalendarMark
import com.ohadsam.specialevents.calendar.Holidays
import com.ohadsam.specialevents.calendar.JewishCalendar
import com.ohadsam.specialevents.domain.CalendarData
import java.time.LocalDate

/** The words and the clock a month's list of times needs, so this file stays pure (no Android, no sunset maths). */
class TimesLabels(
    val date: (LocalDate) -> String,
    val mark: (CalendarMark) -> String,
    val parsha: (LocalDate) -> String?,
    /** Candle lighting on the eve of [LocalDate] (the day before the holy day) as "HH:mm", null when the sun does not set. */
    val candles: (LocalDate) -> String?,
    /** Nightfall at the end of [LocalDate] as "HH:mm". */
    val nightfall: (LocalDate) -> String?,
    val shabbat: (parsha: String?, candles: String?, nightfall: String?) -> String,
    val holyIn: (candles: String) -> String,
    val holyOut: (nightfall: String) -> String,
)

/**
 * Under each month of the year book: every Shabbat with its portion and times, every holiday, fast and Rosh Chodesh, and for holidays the
 * entering and leaving times. One line per thing, in date order. Pure.
 */
object TimesLines {
    fun build(first: LocalDate, inIsrael: Boolean, labels: TimesLabels): List<SheetLine> {
        val lines = ArrayList<SheetLine>()
        for (day in 1..first.lengthOfMonth()) {
            val date = first.withDayOfMonth(day)
            val shabbat = CalendarData.isShabbat(date)
            if (shabbat) {
                lines += SheetLine(labels.date(date), labels.shabbat(labels.parsha(date), labels.candles(date.minusDays(1)), labels.nightfall(date)))
            }
            JewishCalendar.marksOn(date, inIsrael).forEach { lines += SheetLine(labels.date(date), labels.mark(it)) }
            if (!shabbat && Holidays.isYomTov(date, inIsrael)) {
                if (!Holidays.isHolyDay(date.minusDays(1), inIsrael)) labels.candles(date.minusDays(1))?.let { lines += SheetLine(labels.date(date), labels.holyIn(it)) }
                if (!Holidays.isHolyDay(date.plusDays(1), inIsrael)) labels.nightfall(date)?.let { lines += SheetLine(labels.date(date), labels.holyOut(it)) }
            }
        }
        return lines
    }
}
