package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.domain.SpecialEvent

enum class SuggestionReason {
    /** A child of one partner is not yet a child of the other partner of the couple. */
    CO_PARENT,

    /** The person's own "relation" text ("אמא של דנה") names someone the tree does not tie them to yet. */
    RELATION_TEXT,
}

/**
 * A tie the app would add, with the names the screen needs to word it. [link] is exactly what is saved when it is ticked.
 * [parentName]/[childName] describe PARENT ties; [otherName] is the partner (CO_PARENT) or the relation sentence (RELATION_TEXT).
 */
data class LinkSuggestion(val link: PersonLink, val reason: SuggestionReason, val aName: String, val bName: String, val otherName: String = "") {
    /** Stable text key, used to remember a suggestion the user hid. */
    val key: String get() = "${link.fromId}>${link.toId}:${link.kind.name}"
}

/** Finds ties that follow from the ones already known. Pure. */
object LinkSuggester {
    private const val MAX_PARENTS = 2

    /** Everything worth offering now, minus [dismissed] keys. */
    fun all(graph: FamilyGraph, events: List<SpecialEvent>, dismissed: Set<String> = emptySet()): List<LinkSuggestion> =
        (coParents(graph) + fromRelationText(graph, events)).distinctBy { it.key }.filter { it.key !in dismissed }

    /** What a just-added tie makes newly possible: the suggestions of the graph after it that did not exist before. */
    fun newlyPossible(before: FamilyGraph, after: FamilyGraph, events: List<SpecialEvent>, dismissed: Set<String> = emptySet()): List<LinkSuggestion> {
        val old = all(before, events, dismissed).map { it.key }.toSet()
        return all(after, events, dismissed).filter { it.key !in old }
    }

    /** Partners share their children: a child of only one of them is offered the other as a second parent. */
    private fun coParents(graph: FamilyGraph): List<LinkSuggestion> {
        val out = ArrayList<LinkSuggestion>()
        for (c in graph.couples) {
            for ((parent, partner) in listOf(c.a to c.b, c.b to c.a)) {
                for (child in graph.childrenOf[parent].orEmpty()) {
                    val parents = graph.parentsOf[child].orEmpty()
                    if (partner in parents || child == partner || parents.size >= MAX_PARENTS) continue
                    val p = graph.people[partner] ?: continue
                    val ch = graph.people[child] ?: continue
                    out += LinkSuggestion(PersonLink(p.openEventId, ch.openEventId, LinkKind.PARENT), SuggestionReason.CO_PARENT, p.name, ch.name, graph.people[parent]?.name.orEmpty())
                }
            }
        }
        return out
    }

    /** "אמא של דנה" written in an event's relation field, with exactly one person named דנה: a tie is offered. */
    private fun fromRelationText(graph: FamilyGraph, events: List<SpecialEvent>): List<LinkSuggestion> {
        val people = events.filter { it.type in FamilyGraph.PERSON_TYPES && !it.archived }
        val candidates = people.map { LinkCandidate(it.id, it.personName?.takeIf { n -> n.isNotBlank() } ?: it.title) }
        val out = ArrayList<LinkSuggestion>()
        for (e in people) {
            val text = e.relation?.takeIf { it.isNotBlank() } ?: continue
            val resolved = LinkText.resolve(text, candidates.filter { it.id != e.id }) ?: continue
            val link = resolved.linkFor(e.id).normalized()
            if (alreadyTied(graph, link)) continue
            out += LinkSuggestion(link, SuggestionReason.RELATION_TEXT, candidates.first { it.id == e.id }.name, resolved.candidate.name, text)
        }
        return out
    }

    private fun alreadyTied(graph: FamilyGraph, link: PersonLink): Boolean {
        val a = graph.personOfEvent(link.fromId)?.id ?: return false
        val b = graph.personOfEvent(link.toId)?.id ?: return false
        return when (link.kind) {
            LinkKind.PARENT -> a in graph.parentsOf[b].orEmpty()
            LinkKind.SPOUSE -> graph.coupleOf(a, b) != null
            LinkKind.SAME -> a == b
        }
    }
}
