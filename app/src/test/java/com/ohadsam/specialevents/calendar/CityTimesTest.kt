package com.ohadsam.specialevents.calendar

import com.ohadsam.specialevents.location.Places
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CityTimesTest {
    private val friday = LocalDate.of(2026, 10, 16)
    private val cities = CityTimes(listOf(Places.byId("tel_aviv")!!, Places.JERUSALEM, Places.byId("haifa")!!, Places.byId("beer_sheva")!!), TzeitMethod.DEGREES_8_5)

    private fun timeOf(text: String, city: String): String = Regex("$city (\\d\\d:\\d\\d)").find(text)!!.groupValues[1]

    @Test
    fun everyCityGetsItsOwnTimeInTheOrderGiven() {
        val text = cities.candles(friday)!!
        assertEquals(listOf("תל אביב", "ירושלים", "חיפה", "באר שבע"), text.split(" · ").map { it.substringBeforeLast(" ") })
    }

    @Test
    fun jerusalemLightsEarlierThanTelAvivAndNightfallComesAfterCandles() {
        val text = cities.candles(friday)!!
        assertTrue(timeOf(text, "ירושלים") < timeOf(text, "תל אביב"))
        assertTrue(timeOf(cities.nightfall(friday.plusDays(1))!!, "תל אביב") > timeOf(text, "תל אביב"))
    }

    @Test
    fun fastStartsBeforeItEnds() {
        val day = LocalDate.of(2026, 7, 2)
        assertTrue(timeOf(cities.fastStart(day)!!, "תל אביב") < timeOf(cities.fastEnd(day)!!, "תל אביב"))
    }
}
