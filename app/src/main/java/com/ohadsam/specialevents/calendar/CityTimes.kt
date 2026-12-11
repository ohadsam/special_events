package com.ohadsam.specialevents.calendar

import com.ohadsam.specialevents.location.GeoPlace
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Candle lighting, nightfall and fast times for several cities at once, as ready text: "תל אביב 17:12 · ירושלים 16:52".
 * Each city is shown in its own clock. Cities where the sun does not set (or has no time that day) are left out.
 */
class CityTimes(val places: List<GeoPlace>, tzeit: TzeitMethod) {
    private val holy = places.map { it to ZmanimHolyTimes(it, tzeit) }

    private fun join(at: (ZmanimHolyTimes) -> Instant?): String? =
        holy.mapNotNull { (place, times) ->
            at(times)?.let { place.nameHe + " " + DateTimeFormatter.ofPattern("HH:mm").withZone(place.zone).format(it) }
        }.joinToString(" · ").ifEmpty { null }

    /** Candle lighting on the evening of [date] (the day before a Shabbat or Yom Tov). */
    fun candles(date: LocalDate): String? = join { it.candleLighting(date) }

    /** Nightfall at the end of [date]. */
    fun nightfall(date: LocalDate): String? = join { it.havdalah(date) }

    fun fastStart(date: LocalDate): String? = join { it.fastStart(date) }

    fun fastEnd(date: LocalDate): String? = join { it.fastEnd(date) }
}
