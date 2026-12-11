package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.backup.BackupCodec
import com.ohadsam.specialevents.domain.backup.BackupData
import com.ohadsam.specialevents.domain.backup.DecodeResult
import com.ohadsam.specialevents.domain.people.PeoplePlanner
import com.ohadsam.specialevents.domain.people.Person
import com.ohadsam.specialevents.domain.people.PersonCard
import com.ohadsam.specialevents.domain.people.VCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PeopleTest {
    private fun ev(id: Long, name: String?, type: EventType, title: String = name.orEmpty(), personId: Long? = null, lookup: String? = null, phone: String? = null) =
        SpecialEvent(id = id, type = type, title = title, personName = name, origin = OriginDate(CalendarBasis.GREGORIAN, 1980, 3, 1), personId = personId, contactLookupUri = lookup, contactPhone = phone)

    @Test
    fun datesOfTheSameNameShareOneNewCard() {
        val plan = PeoplePlanner.plan(listOf(ev(1, "יוסי כהן", EventType.BIRTHDAY, phone = "0501234567"), ev(2, "יוסי  כהן", EventType.YAHRZEIT)), emptyList())
        assertEquals(1, plan.create.size)
        assertEquals(listOf(1L, 2L), plan.create[0].eventIds)
        assertEquals("0501234567", plan.create[0].person.phone)
    }

    @Test
    fun aDateJoinsAnExistingCardByNameOrContact() {
        val people = listOf(Person(id = 7, name = "רחל לוי"), Person(id = 8, name = "אחר", contactLookupUri = "lookup://x"))
        val plan = PeoplePlanner.plan(listOf(ev(1, "רחל לוי", EventType.BIRTHDAY), ev(2, "שם אחר לגמרי", EventType.BIRTHDAY, lookup = "lookup://x")), people)
        assertEquals(mapOf(1L to 7L, 2L to 8L), plan.attach)
        assertTrue(plan.create.isEmpty())
    }

    @Test
    fun linkedAndOptedOutDatesAreLeftAlone() {
        val people = listOf(Person(id = 7, name = "דנה"))
        val plan = PeoplePlanner.plan(listOf(ev(1, "דנה", EventType.BIRTHDAY, personId = 7), ev(2, "דנה", EventType.YAHRZEIT, personId = PersonCard.NONE)), people)
        assertTrue(plan.isEmpty)
    }

    @Test
    fun aDanglingCardIdIsTreatedAsUnlinked() {
        val plan = PeoplePlanner.plan(listOf(ev(1, "דנה", EventType.BIRTHDAY, personId = 99)), emptyList())
        assertEquals(1, plan.create.size)
    }

    @Test
    fun anniversariesWithoutAPersonNameAreNotGuessed() {
        assertTrue(PeoplePlanner.plan(listOf(ev(1, null, EventType.ANNIVERSARY, title = "יוסי ורחל")), emptyList()).isEmpty)
    }

    @Test
    fun cardsCollectTheirDatesAndFallBackToTheirContactDetails() {
        val cards = PeoplePlanner.cards(listOf(ev(1, "דנה", EventType.BIRTHDAY, personId = 7, phone = "050"), ev(2, "דנה", EventType.YAHRZEIT, personId = 7)), listOf(Person(id = 7, name = "דנה"), Person(id = 8, name = "ריק")))
        assertEquals(2, cards[0].events.size)
        assertEquals("050", cards[0].phone)
        assertTrue(cards[1].events.isEmpty())
    }

    @Test
    fun vCardCarriesNameContactBirthdayAndDates() {
        val card = PersonCard(Person(id = 1, name = "יוסי כהן", email = "a@b.c", notes = "שורה; עם, תווים"), listOf(ev(1, "יוסי כהן", EventType.BIRTHDAY, phone = "0501234567")))
        val text = VCard.build(listOf(card)) { "יום הולדת" }
        assertTrue(text.startsWith("BEGIN:VCARD\r\nVERSION:3.0"))
        assertTrue(text.contains("FN:יוסי כהן"))
        assertTrue(text.contains("N:כהן;יוסי;;;"))
        assertTrue(text.contains("TEL;TYPE=CELL:0501234567"))
        assertTrue(text.contains("EMAIL;TYPE=INTERNET:a@b.c"))
        assertTrue(text.contains("BDAY:1980-03-01"))
        assertTrue(text.contains("NOTE:שורה\\; עם\\, תווים\\nיום הולדת"))
        assertTrue(text.trimEnd().endsWith("END:VCARD"))
    }

    @Test
    fun vCardFileIsReadLeniently() {
        val text = "BEGIN:VCARD\r\nVERSION:3.0\r\nN:כהן;יוסי;;;\r\nFN:יוסי כהן\r\nTEL;TYPE=CELL:050-123\r\n 4567\r\nEMAIL;TYPE=INTERNET:y@x.co\r\nBDAY:1980-03-01\r\nNOTE:שורה\\; ועוד\r\nEND:VCARD\r\n" +
            "BEGIN:VCARD\nVERSION:2.1\nN:לוי;רחל\nBDAY:--0214\nEND:VCARD\nBEGIN:VCARD\nTEL:1\nEND:VCARD"
        val entries = VCard.parse(text)
        assertEquals(2, entries.size)
        assertEquals("יוסי כהן", entries[0].name)
        assertEquals("050-1234567", entries[0].phone)
        assertEquals("y@x.co", entries[0].email)
        assertEquals(OriginDate(CalendarBasis.GREGORIAN, 1980, 3, 1), entries[0].birthday)
        assertEquals("שורה; ועוד", entries[0].note)
        assertEquals("רחל לוי", entries[1].name)
        assertEquals(OriginDate(CalendarBasis.GREGORIAN, null, 2, 14), entries[1].birthday)
    }

    @Test
    fun anImpossibleBirthdayIsDropped() {
        assertEquals(null, VCard.parseBirthday("1980-02-31"))
        assertEquals(null, VCard.parseBirthday("garbage"))
    }

    @Test
    fun peopleAndTheirLinksSurviveABackup() {
        val data = BackupData(
            events = listOf(ev(1, "דנה", EventType.BIRTHDAY, personId = 7), ev(2, "דנה", EventType.YAHRZEIT, personId = PersonCard.NONE)),
            rules = emptyList(), checklist = emptyList(), templates = emptyList(),
            people = listOf(Person(id = 7, name = "דנה", phone = "050", email = "d@x.y", relation = "אחות", notes = "n", gender = Gender.FEMALE)),
        )
        val back = (BackupCodec.decode(BackupCodec.encode(data, "2026-12-11", "test")) as DecodeResult.Ok).data
        assertEquals(data.people, back.people)
        assertEquals(listOf(7L, PersonCard.NONE), back.events.map { it.personId })
        assertFalse(back.people.isEmpty())
    }
}
