package com.ohadsam.specialevents.domain

import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.domain.backup.BackupCodec
import com.ohadsam.specialevents.domain.backup.BackupData
import com.ohadsam.specialevents.domain.backup.DecodeResult
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.family.FamilyLayout
import com.ohadsam.specialevents.domain.family.FamilyTreeSvg
import com.ohadsam.specialevents.domain.family.Gedcom
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.family.Relation
import com.ohadsam.specialevents.domain.family.TreeScope
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyTreeTest {
    private fun person(id: Long, name: String, year: Int, type: EventType = EventType.BIRTHDAY, gender: Gender? = null) =
        SpecialEvent(id = id, type = type, title = name, personName = name, gender = gender, origin = OriginDate(CalendarBasis.GREGORIAN, year, 3, 1))

    // Grandparents 1+2 -> parents 3+4 -> children 5, 6
    private val events = listOf(
        person(1, "סבא", 1940, gender = Gender.MALE), person(2, "סבתא", 1942, gender = Gender.FEMALE),
        person(3, "אבא", 1966, gender = Gender.MALE), person(4, "אמא", 1968, gender = Gender.FEMALE),
        person(5, "דנה", 1995, gender = Gender.FEMALE), person(6, "רון", 1998, gender = Gender.MALE),
    )
    private val links = listOf(
        PersonLink(1, 3, LinkKind.PARENT), PersonLink(2, 3, LinkKind.PARENT), PersonLink(1, 2, LinkKind.SPOUSE),
        PersonLink(3, 5, LinkKind.PARENT), PersonLink(4, 5, LinkKind.PARENT), PersonLink(3, 6, LinkKind.PARENT), PersonLink(4, 6, LinkKind.PARENT),
        PersonLink(3, 4, LinkKind.SPOUSE),
    )
    private val graph = FamilyGraph.build(events, links)

    @Test
    fun relationsAreNamedFromTheShortestPath() {
        assertEquals(Relation.GRANDPARENT, graph.relationOf(5, 1))
        assertEquals(Relation.GRANDCHILD, graph.relationOf(1, 5))
        assertEquals(Relation.SIBLING, graph.relationOf(5, 6))
        assertEquals(Relation.PARENT, graph.relationOf(5, 4))
        assertEquals(Relation.CHILD, graph.relationOf(4, 5))
        assertEquals(Relation.SPOUSE, graph.relationOf(3, 4))
        assertEquals(Relation.PARENT_IN_LAW, graph.relationOf(4, 1))
        assertEquals(Relation.SELF, graph.relationOf(5, 5))
    }

    @Test
    fun aBirthdayAndAMemorialOfOnePersonShareABox() {
        val extra = events + person(11, "סבא", 2019, EventType.YAHRZEIT)
        val g = FamilyGraph.build(extra, links + PersonLink(1, 11, LinkKind.SAME))
        val grandpa = g.people.getValue(1)
        assertEquals(listOf(1L, 11L), grandpa.eventIds)
        assertEquals(1940, grandpa.birth?.year)
        assertEquals(2019, grandpa.death?.year)
        assertEquals(6, g.people.size)
        assertNotNull(g.personOfEvent(11))
    }

    @Test
    fun anAnniversaryEventGivesTheWeddingDateOfACouple() {
        val wedding = SpecialEvent(id = 20, type = EventType.ANNIVERSARY, title = "סבא וסבתא", origin = OriginDate(CalendarBasis.GREGORIAN, 1962, 6, 3))
        val g = FamilyGraph.build(events + wedding, links.map { if (it.kind == LinkKind.SPOUSE && it.fromId == 1L) it.copy(viaId = 20) else it })
        assertEquals(1962, g.coupleOf(1, 2)?.wedding?.year)
        assertNull(g.coupleOf(3, 4)?.wedding)
    }

    @Test
    fun layoutPutsGenerationsInRowsAndCentresChildrenUnderParents() {
        val layout = FamilyLayout.compute(graph)
        val byId = layout.nodes.associateBy { it.person.id }
        assertEquals(setOf(0, 1, 2), layout.nodes.map { it.generation }.toSet())
        assertEquals(byId.getValue(1).y, byId.getValue(2).y, 0.01f)
        assertTrue(byId.getValue(3).y > byId.getValue(1).y && byId.getValue(5).y > byId.getValue(3).y)
        // Spouses sit next to each other, nobody overlaps in a row.
        layout.nodes.groupBy { it.generation }.values.forEach { row ->
            val sorted = row.sortedBy { it.x }
            sorted.zipWithNext().forEach { (a, b) -> assertTrue("overlap in row", b.x >= a.x + layout.nodeWidth) }
        }
        val parentsMid = (byId.getValue(3).x + byId.getValue(4).x + layout.nodeWidth) / 2f
        val kidsMid = (byId.getValue(5).x + byId.getValue(6).x + layout.nodeWidth) / 2f
        assertEquals(parentsMid, kidsMid, FamilyLayout.NODE_W)
        assertTrue(layout.edges.isNotEmpty() && layout.width > 0f && layout.height > 0f)
    }

    @Test
    fun scopeNarrowsToAncestorsOrDescendantsOfTheFocus() {
        val ancestors = FamilyLayout.compute(graph, focus = 5, scope = TreeScope.ANCESTORS).nodes.map { it.person.id }.toSet()
        assertEquals(setOf(1L, 2L, 3L, 4L, 5L), ancestors)
        val descendants = FamilyLayout.compute(graph, focus = 3, scope = TreeScope.DESCENDANTS).nodes.map { it.person.id }.toSet()
        assertEquals(setOf(3L, 4L, 5L, 6L), descendants)
    }

    @Test
    fun emptyGraphGivesAnEmptyLayoutAndBrokenLinksAreIgnored() {
        assertTrue(FamilyLayout.compute(FamilyGraph.build(events, emptyList())).nodes.isEmpty())
        val g = FamilyGraph.build(events, listOf(PersonLink(1, 99, LinkKind.PARENT), PersonLink(2, 2, LinkKind.SPOUSE)))
        assertTrue(g.people.isEmpty())
    }

    @Test
    fun svgDrawsEveryPersonAndGedcomListsFamilies() {
        val layout = FamilyLayout.compute(graph)
        val svg = FamilyTreeSvg.build(layout, lines = { listOf("נולד: ${it.birth?.year}") }, wedding = { "1962" }, accent = "#4527A0", rtl = true, title = "עץ")
        assertTrue(svg.startsWith("<svg") && svg.endsWith("</svg>"))
        listOf("סבא", "סבתא", "אבא", "אמא", "דנה", "רון").forEach { assertTrue("missing $it", svg.contains(">$it<")) }
        assertTrue(svg.contains("polyline"))
        val ged = Gedcom.build(graph, "PresentSimple", LocalDate.of(2026, 12, 10))
        assertTrue(ged.startsWith("0 HEAD") && ged.trimEnd().endsWith("0 TRLR"))
        assertEquals(6, Regex("^0 @I\\d+@ INDI$", RegexOption.MULTILINE).findAll(ged).count())
        assertTrue(ged.contains("1 HUSB") && ged.contains("1 WIFE") && ged.contains("1 CHIL") && ged.contains("1 FAMC") && ged.contains("1 FAMS"))
        assertTrue(ged.contains("2 DATE 1 MAR 1995"))
    }

    @Test
    fun mirroringTwiceGivesTheSameLayout() {
        val layout = FamilyLayout.compute(graph)
        val back = layout.mirrored().mirrored()
        layout.nodes.zip(back.nodes).forEach { (a, b) -> assertEquals(a.x, b.x, 0.01f) }
        assertEquals(layout.nodes.first().x, layout.width - layout.mirrored().nodes.first().x - layout.nodeWidth, 0.01f)
    }

    @Test
    fun familyTiesSurviveABackupRoundTrip() {
        val data = BackupData(events, emptyList(), emptyList(), emptyList(), links = links + PersonLink(1, 11, LinkKind.SAME, null))
        val text = BackupCodec.encode(data, "2026-12-10", "test")
        val decoded = (BackupCodec.decode(text) as DecodeResult.Ok).data
        assertEquals(data.links.toSet(), decoded.links.toSet())
        assertTrue((BackupCodec.decode(text.replace("\"kind\": \"PARENT\"", "\"kind\": \"NOPE\"")) as DecodeResult.Ok).data.links.none { it.kind == LinkKind.PARENT })
    }

    @Test
    fun branchColorsFollowTheTopAncestorAndMarriedInPeopleJoinTheirSpouse() {
        val colors = com.ohadsam.specialevents.domain.family.BranchColors.assign(graph)
        assertEquals(1, colors.values.toSet().size)
        val other = FamilyGraph.build(events + person(7, "זר", 1970), links)
        val more = com.ohadsam.specialevents.domain.family.BranchColors.assign(other)
        assertEquals(colors[4L], more[4L])
        assertTrue(more[7L] != more[1L])
    }

    @Test
    fun treeSvgShowsBranchColourPhotoAndMemorialMarkSafely() {
        val dead = events.map { if (it.id == 1L) it.copy(type = EventType.YAHRZEIT) else it }
        val g = FamilyGraph.build(dead, links)
        val svg = FamilyTreeSvg.build(
            FamilyLayout.compute(g),
            lines = { emptyList() },
            wedding = { null },
            accent = "#4527A0",
            rtl = false,
            branchColors = mapOf(3L to "#00796B", 5L to "javascript:x"),
            photos = mapOf(3L to "data:image/jpeg;base64,AAAA", 5L to "http://evil/x.png"),
        )
        assertTrue(svg.contains("stroke=\"#00796B\""))
        assertTrue(svg.contains("data:image/jpeg;base64,AAAA"))
        assertTrue(!svg.contains("evil") && !svg.contains("javascript"))
        assertTrue(svg.contains("fill=\"#FFB300\""))
    }
}
