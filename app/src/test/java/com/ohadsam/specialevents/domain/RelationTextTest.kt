package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.datetext.DateParse
import com.ohadsam.specialevents.domain.datetext.DateTextParser
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class RelationTextTest {
    private val today = LocalDate.of(2026, 12, 12)
    private fun ok(text: String) = DateTextParser.parse(text, today) as DateParse.Ok

    @Test
    fun hebrewRelationAndDate() {
        val r = ok("אמא של דנה נולדה ב-17.10.1960")
        assertEquals("אמא של דנה", r.relation?.label)
        assertEquals(Gender.FEMALE, r.relation?.gender)
        assertEquals(1960, r.date.year)
        assertEquals(10, r.date.month)
    }

    @Test
    fun aNameThatIsAMonthIsNotReadAsTheMonth() {
        val r = ok("אחות של מאי נולדה ב-3.4.1990")
        assertEquals("אחות של מאי", r.relation?.label)
        assertEquals(4, r.date.month)
        assertEquals(3, r.date.day)
    }

    @Test
    fun maleAndEnglishForms() {
        assertEquals(Gender.MALE, ok("אבא של יוסי נולד ב-1.1.1950").relation?.gender)
        val e = ok("Dana's mother born 17 October 1960")
        assertEquals("mother of Dana", e.relation?.label)
        assertEquals(Gender.FEMALE, e.relation?.gender)
        assertEquals("brother of Avi", ok("brother of avi born 5 March 1980").relation?.label)
    }

    @Test
    fun noRelationLeavesTheParseAsBefore() {
        val r = ok("נולד ב-17.10.1980")
        assertNull(r.relation)
        assertNotNull(r.date)
        assertEquals(1980, r.date.year)
    }
}
