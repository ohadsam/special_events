package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.family.Gedcom
import com.ohadsam.specialevents.domain.family.GedcomImport
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.PersonLink
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GedcomImportTest {
    private val sample = """
        0 HEAD
        1 CHAR UTF-8
        0 @I1@ INDI
        1 NAME Yosef /Levi/
        1 SEX M
        1 BIRT
        2 DATE 14 MAR 1938
        1 DEAT
        2 DATE ABT 2 FEB 2010
        0 @I2@ INDI
        1 NAME Rachel /Levi/
        1 SEX F
        1 BIRT
        2 DATE 1941
        0 @I3@ INDI
        1 NAME Avi /Levi/
        1 BIRT
        2 DATE 5 JUN 1964
        0 @F1@ FAM
        1 HUSB @I1@
        1 WIFE @I2@
        1 CHIL @I3@
        1 MARR
        2 DATE 3 JUN 1962
        0 TRLR
    """.trimIndent()

    @Test
    fun readsPeopleFamiliesAndDates() {
        val d = GedcomImport.parse(sample)
        assertEquals(3, d.people.size)
        assertEquals("Yosef Levi", d.people[0].name)
        assertEquals(Gender.MALE, d.people[0].gender)
        assertEquals(LocalDate.of(1938, 3, 14), d.people[0].birth)
        assertEquals(LocalDate.of(2010, 2, 2), d.people[0].death)
        assertNull(d.people[1].birth)
        assertEquals(1, d.unusableDates)
        assertEquals(1, d.families.size)
        assertEquals("@I1@", d.families[0].husband)
        assertEquals(listOf("@I3@"), d.families[0].children)
        assertEquals(LocalDate.of(1962, 6, 3), d.families[0].marriage)
    }

    @Test
    fun onlyCompleteCivilDatesAreAccepted() {
        assertEquals(LocalDate.of(1950, 3, 12), GedcomImport.parseDate("12 mar 1950"))
        assertEquals(LocalDate.of(1950, 3, 12), GedcomImport.parseDate("@#DGREGORIAN@ 12 MAR 1950"))
        assertNull(GedcomImport.parseDate("@#DHEBREW@ 15 TSH 5740"))
        assertNull(GedcomImport.parseDate("BEF 12 MAR 1950"))
        assertNull(GedcomImport.parseDate("MAR 1950"))
        assertNull(GedcomImport.parseDate("31 FEB 1950"))
    }

    @Test
    fun garbageProducesNothing() {
        val d = GedcomImport.parse("hello\nthis is not gedcom\n\u0000\u0001")
        assertEquals(0, d.people.size)
    }

    @Test
    fun ourOwnExportCanBeReadBack() {
        fun person(id: Long, name: String, year: Int, gender: Gender) =
            SpecialEvent(id = id, type = EventType.BIRTHDAY, title = name, personName = name, gender = gender, origin = OriginDate(CalendarBasis.GREGORIAN, year, 3, 1))
        val events = listOf(person(1, "Dad Cohen", 1960, Gender.MALE), person(2, "Mom Cohen", 1962, Gender.FEMALE), person(3, "Kid Cohen", 1990, Gender.FEMALE))
        val links = listOf(PersonLink(1, 3, LinkKind.PARENT), PersonLink(2, 3, LinkKind.PARENT), PersonLink(1, 2, LinkKind.SPOUSE))
        val text = Gedcom.build(FamilyGraph.build(events, links), "test", LocalDate.of(2026, 12, 11))
        val back = GedcomImport.parse(text)
        assertEquals(3, back.people.size)
        assertEquals(setOf("Dad Cohen", "Mom Cohen", "Kid Cohen"), back.people.map { it.name }.toSet())
        assertEquals(1, back.families.size)
        assertEquals(1, back.families[0].children.size)
    }
}
