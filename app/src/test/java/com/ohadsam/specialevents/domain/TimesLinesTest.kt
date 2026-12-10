package com.ohadsam.specialevents.domain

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
}
