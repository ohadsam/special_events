package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.family.LinkCandidate
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.LinkRole
import com.ohadsam.specialevents.domain.family.LinkSuggester
import com.ohadsam.specialevents.domain.family.LinkText
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.family.SuggestionReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkSuggesterTest {
    private fun person(id: Long, name: String, relation: String? = null) =
        SpecialEvent(id = id, type = EventType.BIRTHDAY, title = name, personName = name, relation = relation, origin = OriginDate(CalendarBasis.GREGORIAN, 1970, 3, 1))

    private val events = listOf(person(1, "דנה"), person(2, "יוסי"), person(3, "נועה"), person(4, "גל"))

    private fun graph(vararg links: PersonLink) = FamilyGraph.build(events, links.toList())

    @Test
    fun aSpouseIsOfferedAsTheOtherParentOfTheChildren() {
        val g = graph(PersonLink(1, 3, LinkKind.PARENT), PersonLink(1, 2, LinkKind.SPOUSE))
        val s = LinkSuggester.all(g, events)
        assertEquals(1, s.size)
        assertEquals(PersonLink(2, 3, LinkKind.PARENT), s[0].link)
        assertEquals(SuggestionReason.CO_PARENT, s[0].reason)
    }

    @Test
    fun nothingIsOfferedWhenTheChildAlreadyHasTwoParents() {
        val g = graph(PersonLink(1, 3, LinkKind.PARENT), PersonLink(4, 3, LinkKind.PARENT), PersonLink(1, 2, LinkKind.SPOUSE))
        assertTrue(LinkSuggester.all(g, events).isEmpty())
    }

    @Test
    fun onlyTheNewPossibilitiesAfterATieAreReported() {
        val before = graph(PersonLink(1, 3, LinkKind.PARENT))
        val after = graph(PersonLink(1, 3, LinkKind.PARENT), PersonLink(1, 2, LinkKind.SPOUSE))
        assertEquals(listOf(PersonLink(2, 3, LinkKind.PARENT)), LinkSuggester.newlyPossible(before, after, events).map { it.link })
        assertTrue(LinkSuggester.newlyPossible(after, after, events).isEmpty())
    }

    @Test
    fun hidingASuggestionRemovesItWhileOthersStay() {
        val g = graph(PersonLink(1, 3, LinkKind.PARENT), PersonLink(1, 4, LinkKind.PARENT), PersonLink(1, 2, LinkKind.SPOUSE))
        val all = LinkSuggester.all(g, events)
        assertEquals(2, all.size)
        assertEquals(1, LinkSuggester.all(g, events, setOf(all[0].key)).size)
    }

    @Test
    fun theRelationTextOfADateBecomesASuggestion() {
        val withText = events.map { if (it.id == 1L) it.copy(relation = "אמא של נועה") else it }
        val s = LinkSuggester.all(FamilyGraph.build(withText, emptyList()), withText)
        assertEquals(listOf(PersonLink(1, 3, LinkKind.PARENT)), s.map { it.link })
        assertEquals(SuggestionReason.RELATION_TEXT, s[0].reason)
        // once the tie exists it is not offered again
        assertTrue(LinkSuggester.all(FamilyGraph.build(withText, listOf(PersonLink(1, 3, LinkKind.PARENT))), withText).isEmpty())
    }

    @Test
    fun linkTextParsesRolesAndCompletes() {
        val names = listOf(LinkCandidate(1, "דנה לוי"), LinkCandidate(2, "דני כהן"), LinkCandidate(3, "יוסי"))
        assertEquals(LinkRole.PARENT_OF, LinkText.parse("אמא של דנה")?.role)
        assertEquals(LinkRole.CHILD_OF, LinkText.parse("בת של יוסי")?.role)
        assertEquals(LinkRole.SPOUSE_OF, LinkText.parse("בן זוג של יוסי")?.role)
        assertEquals(LinkRole.PARENT_OF, LinkText.parse("mother of Dana")?.role)
        assertNull(LinkText.parse("דוד של דנה"))
        assertEquals("אמא של ", LinkText.completions("אמ", names).first())
        assertEquals(listOf("אמא של דנה לוי", "אמא של דני כהן"), LinkText.completions("אמא של ד", names))
        assertTrue(LinkText.completions("", names).isNotEmpty())
    }

    @Test
    fun resolveNeedsOneClearPerson() {
        val names = listOf(LinkCandidate(1, "דנה לוי"), LinkCandidate(2, "דני כהן"), LinkCandidate(3, "דנה כהן"))
        assertNull(LinkText.resolve("אמא של דנה", names)) // two Danas
        assertEquals(2L, LinkText.resolve("אמא של דני", names)?.candidate?.id)
        val r = LinkText.resolve("אמא של דנה לוי", names)
        assertNotNull(r)
        assertEquals(PersonLink(9, 1, LinkKind.PARENT), r!!.linkFor(9))
        assertEquals(PersonLink(1, 9, LinkKind.PARENT), LinkText.resolve("בת של דנה לוי", names)!!.linkFor(9))
    }
}
