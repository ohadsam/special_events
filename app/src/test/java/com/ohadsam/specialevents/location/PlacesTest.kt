package com.ohadsam.specialevents.location

import org.junit.Assert.assertEquals
import org.junit.Test

class PlacesTest {
    @Test
    fun candleMinutesPerRegion() {
        assertEquals(20, Places.byId("tel_aviv")!!.candleLightingMinutes)
        assertEquals(20, Places.byId("haifa")!!.candleLightingMinutes)
        assertEquals(40, Places.byId("jerusalem")!!.candleLightingMinutes)
    }
}
