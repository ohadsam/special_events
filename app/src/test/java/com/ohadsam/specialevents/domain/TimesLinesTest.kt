package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.print.SheetLine
import com.ohadsam.specialevents.domain.print.TimesLabels
import com.ohadsam.specialevents.domain.print.TimesLines
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TimesLinesTest {
    private val labels = TimesLabels(
        date = { "d${it.dayOfMonth}" },
        mark = { "mark" },
        parsha = { "p" },
        candles = { "16:00" },
        nightfall = { "17:00" },
        shabbat = { p, c, n -> "S $p $c $n" },
        holyIn = { "in $it" },
        holyOut = { "out $it" },
    )

    @Test
    fun everyShabbatOfTheMonthGetsALineWithItsTimes() {
        val lines = TimesLines.build(LocalDate.of(2026, 10, 1), inIsrael = true, labels = labels)
        val shabbatot = lines.filter { it.text.startsWith("S ") }
        assertEquals(listOf("d3", "d10", "d17", "d24", "d31"), shabbatot.map { it.date })
        assertTrue(shabbatot.all { it.text == "S p 16:00 17:00" })
    }

    @Test
    fun aHolidayThatIsNotShabbatHasEnteringAndLeavingTimes() {
        // First day of Pesach 2026 is Thursday 2 April; Friday is not a holy day, so it is entered and left on the same date.
        val lines = TimesLines.build(LocalDate.of(2026, 4, 1), inIsrael = true, labels = labels).filter { it.date == "d2" }
        assertTrue(lines.any { it.text == "in 16:00" })
        assertTrue(lines.any { it.text == "out 17:00" })
    }

    @Test
    fun linesComeInDateOrderWithinTheMonth() {
        val days = TimesLines.build(LocalDate.of(2026, 9, 1), inIsrael = true, labels = labels).map { it.date.removePrefix("d").toInt() }
        assertEquals(days.sorted(), days)
    }

    @Test
    fun fastDaysGetStartAndEndTimes_tishaBavOnlyTheEnd() {
        val withFast = TimesLabels(
            date = { "d${it.dayOfMonth}" },
            mark = { it.kind.name },
            parsha = { null },
            candles = { null },
            nightfall = { null },
            shabbat = { _, _, _ -> "S" },
            holyIn = { "in $it" },
            holyOut = { "out $it" },
            fastStart = { "04:00" },
            fastEnd = { "19:00" },
            fastLine = { start, end -> "fast ${start ?: "-"} $end" },
        )
        val lines = TimesLines.build(LocalDate.of(2026, 7, 1), inIsrael = true, labels = withFast).map { it.text }
        assertTrue(lines.contains("fast 04:00 19:00"))
        assertTrue(lines.contains("fast - 19:00"))
        // The default labels (no fast clock) add nothing.
        assertTrue(TimesLines.build(LocalDate.of(2026, 7, 1), inIsrael = true, labels = labels).none { it.text.isEmpty() })
    }

    @Test
    fun shabbatPartsAreSeparateLinesAndOnlyTheFirstHasADate() {
        val multi = TimesLabels(
            date = { "d${it.dayOfMonth}" },
            mark = { "mark" },
            parsha = { "p" },
            candles = { "TLV 16:00 · JLM 15:40" },
            nightfall = { "TLV 17:00 · JLM 17:01" },
            shabbat = { p, c, n -> listOfNotNull(p, "in $c", "out $n").joinToString("\n") },
            holyIn = { "in $it" },
            holyOut = { "out $it" },
        )
        val lines = TimesLines.build(LocalDate.of(2026, 10, 1), inIsrael = true, labels = multi)
        val i = lines.indexOfFirst { it.date == "d3" && it.text == "p" }
        assertTrue(i >= 0)
        assertEquals(SheetLine("", "in TLV 16:00 · JLM 15:40"), lines[i + 1])
        assertEquals(SheetLine("", "out TLV 17:00 · JLM 17:01"), lines[i + 2])
    }

    @Test
    fun onlyTheRequestedDaysAreListed() {
        val range = LocalDate.of(2026, 10, 10)..LocalDate.of(2026, 10, 16)
        val lines = TimesLines.build(LocalDate.of(2026, 10, 1), inIsrael = true, labels = labels, only = range)
        val days = lines.filter { it.date.isNotEmpty() }.map { it.date.removePrefix("d").toInt() }
        assertTrue(10 in days)
        assertTrue(days.all { it in 10..16 })
    }
}
