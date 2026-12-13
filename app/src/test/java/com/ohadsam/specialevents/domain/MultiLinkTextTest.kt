package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.domain.family.LinkCandidate
import com.ohadsam.specialevents.domain.family.LinkRole
import com.ohadsam.specialevents.domain.family.MultiLinkText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLinkTextTest {
    private val people = listOf(LinkCandidate(1, "דנה לוי"), LinkCandidate(2, "דני כהן"), LinkCandidate(3, "יוסי מזרחי"))

    @Test
    fun relationTypedOnceAppliesToTheNames() {
        val r = MultiLinkText.resolve("אמא של דנה, דני, יוסי", people)
        assertEquals(listOf(1L, 2L, 3L), r.resolved.map { it.candidate.id })
        assertTrue(r.resolved.all { it.role == LinkRole.PARENT_OF })
        assertTrue(r.unclear.isEmpty())
    }

    @Test
    fun anotherRelationWordSwitchesTheRelation() {
        val r = MultiLinkText.resolve("אמא של דנה, בן של יוסי", people)
        assertEquals(listOf(LinkRole.PARENT_OF, LinkRole.CHILD_OF), r.resolved.map { it.role })
    }

    @Test
    fun unknownPiecesAreReportedAndDuplicatesDropped() {
        val r = MultiLinkText.resolve("אמא של דנה, דנה, שמעון", people)
        assertEquals(1, r.resolved.size)
        assertEquals(listOf("שמעון"), r.unclear)
    }

    @Test
    fun englishAndOtherSeparators() {
        val r = MultiLinkText.resolve("mother of דנה; דני\nיוסי", people)
        assertEquals(3, r.resolved.size)
    }

    @Test
    fun completionsKeepEarlierPiecesAndSkipPeopleAlreadyNamed() {
        val c = MultiLinkText.completions("אמא של דנה, ד", people)
        assertEquals(listOf("אמא של דנה, דני כהן"), c.filter { it.contains("דני") })
        assertTrue(MultiLinkText.completions("אמא של ד", people).any { it == "אמא של דנה לוי" })
    }
}
