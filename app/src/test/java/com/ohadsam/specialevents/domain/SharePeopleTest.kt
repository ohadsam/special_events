package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.backup.BackupData
import com.ohadsam.specialevents.domain.share.ShareField
import com.ohadsam.specialevents.domain.share.SharePlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharePeopleTest {
    private val dana = SpecialEvent(id = 1, type = EventType.BIRTHDAY, title = "דנה לוי", personName = "דנה לוי", origin = OriginDate(CalendarBasis.GREGORIAN, 1980, 10, 17))
    private val avi = dana.copy(id = 2, type = EventType.ANNIVERSARY, title = "אבי ושרה", personName = null)
    private val all = BackupData(events = listOf(dana, avi), rules = emptyList(), checklist = emptyList(), templates = emptyList())

    @Test
    fun personCardTravelsOnlyWhenChosenAndWithoutDeviceLinks() {
        val card = com.ohadsam.specialevents.domain.people.Person(id = 9, name = "דנה לוי", phone = "050-1", email = "d@x.com", contactLookupUri = "content://x", photoUri = "/p.jpg", notes = "n")
        val withCard = all.copy(events = listOf(dana.copy(personId = 9), avi), people = listOf(card, card.copy(id = 10, name = "אחר")))
        assertTrue(SharePlanner.build(setOf(1L), withCard, SharePlanner.DEFAULT_FIELDS).people.isEmpty())
        assertNull(SharePlanner.build(setOf(1L), withCard, SharePlanner.DEFAULT_FIELDS).events[0].personId)
        val shared = SharePlanner.build(setOf(1L), withCard, setOf(ShareField.PEOPLE))
        assertEquals(listOf(9L), shared.people.map { it.id })
        assertEquals(9L, shared.events[0].personId)
        assertNull(shared.people[0].phone); assertNull(shared.people[0].notes); assertNull(shared.people[0].photoUri); assertNull(shared.people[0].contactLookupUri)
        assertEquals("050-1", SharePlanner.build(setOf(1L), withCard, setOf(ShareField.PEOPLE, ShareField.CONTACT)).people[0].phone)
    }
}
