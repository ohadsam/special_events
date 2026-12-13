package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.family.Ties
import org.junit.Assert.assertEquals
import org.junit.Test

class TiesTest {
    private fun ev(id: Long, name: String) = SpecialEvent(id = id, title = name, type = EventType.BIRTHDAY, personName = name, origin = OriginDate(CalendarBasis.GREGORIAN, 2000, 1, 1))

    @Test
    fun tiesAreSeenFromTheCardsDates() {
        val events = listOf(ev(1, "דנה"), ev(2, "דני"), ev(3, "יוסי"))
        val links = listOf(PersonLink(1, 2, LinkKind.PARENT), PersonLink(3, 1, LinkKind.SPOUSE), PersonLink(2, 3, LinkKind.SAME))
        val mine = Ties.of(setOf(1L), events, links)
        assertEquals(listOf("דני", "יוסי"), mine.map { it.otherName })
        assertEquals(listOf(true, false), mine.map { it.mineIsFrom })
        // "same person" links are not ties, and ties between a person's own dates are skipped
        assertEquals(listOf("דנה"), Ties.of(setOf(2L), events, links).map { it.otherName })
        assertEquals(emptyList<Any>(), Ties.of(setOf(1L, 2L), events, listOf(PersonLink(1, 2, LinkKind.PARENT))))
    }
}
