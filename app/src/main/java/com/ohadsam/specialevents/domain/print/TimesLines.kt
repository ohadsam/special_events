package com.ohadsam.specialevents.domain.print

import com.ohadsam.specialevents.calendar.CalendarMark
import com.ohadsam.specialevents.calendar.Holidays
import com.ohadsam.specialevents.calendar.JewishCalendar
import com.ohadsam.specialevents.calendar.MarkKind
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
    /** Fast start ("HH:mm"; null when unknown) and end of a fast on [LocalDate]; both default to nothing so older callers keep working. */
    val fastStart: (LocalDate) -> String? = { null },
    val fastEnd: (LocalDate) -> String? = { null },
    /** The line for a fast day: [start] is null on Tisha B'Av (it begins at sunset the evening before). */
    val fastLine: (start: String?, end: String) -> String = { _, _ -> "" },
)

/**
 * Under each month of the year book: every Shabbat with its portion and times, every holiday, fast and Rosh Chodesh, and for holidays the
 * entering and leaving times. One line per thing, in date order. Pure.
 */
object TimesLines {
    fun build(first: LocalDate, inIsrael: Boolean, labels: TimesLabels, only: ClosedRange<LocalDate>? = null): List<SheetLine> {
        val lines = ArrayList<SheetLine>()
        for (day in 1..first.lengthOfMonth()) {
            val date = first.withDayOfMonth(day)
            if (only != null && date !in only) continue
            val shabbat = CalendarData.isShabbat(date)
            if (shabbat) {
                // One line per part ("parsha", "candle lighting in ...", "nightfall in ..."), so several cities stay readable; later parts have no date.
                labels.shabbat(labels.parsha(date), labels.candles(date.minusDays(1)), labels.nightfall(date)).split("\n").forEachIndexed { i, part ->
                    lines += SheetLine(if (i == 0) labels.date(date) else "", part)
                }
            }
            JewishCalendar.marksOn(date, inIsrael).forEach { mark ->
                lines += SheetLine(labels.date(date), labels.mark(mark))
                if (mark.fast) labels.fastEnd(date)?.let { end ->
                    val start = if (mark.kind == MarkKind.TISHA_BAV) null else labels.fastStart(date)
                    labels.fastLine(start, end).split("\n").forEachIndexed { i, part -> lines += SheetLine(if (i == 0) labels.date(date) else "", part) }
                }
            }
            if (!shabbat && Holidays.isYomTov(date, inIsrael)) {
                if (!Holidays.isHolyDay(date.minusDays(1), inIsrael)) labels.candles(date.minusDays(1))?.let { lines += SheetLine(labels.date(date), labels.holyIn(it)) }
                if (!Holidays.isHolyDay(date.plusDays(1), inIsrael)) labels.nightfall(date)?.let { lines += SheetLine(labels.date(date), labels.holyOut(it)) }
            }
        }
        return lines
    }
}
