package com.ohadsam.specialevents.domain.family

import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.SpecialEvent

/**
 * The people and ties behind the tree. Built from the events that are named in at least one link; birthday and memorial events
 * joined by a [LinkKind.SAME] link become one person. Pure.
 */
class FamilyGraph private constructor(
    val people: Map<Long, TreePerson>,
    val parentsOf: Map<Long, List<Long>>,
    val childrenOf: Map<Long, List<Long>>,
    val couples: List<Couple>,
) {
    val spousesOf: Map<Long, List<Long>> by lazy {
        val m = HashMap<Long, MutableList<Long>>()
        couples.forEach { c ->
            m.getOrPut(c.a) { ArrayList() }.add(c.b)
            m.getOrPut(c.b) { ArrayList() }.add(c.a)
        }
        m
    }

    fun coupleOf(a: Long, b: Long): Couple? = couples.firstOrNull { (it.a == a && it.b == b) || (it.a == b && it.b == a) }

    fun siblingsOf(id: Long): List<Long> = parentsOf[id].orEmpty().flatMap { childrenOf[it].orEmpty() }.distinct().filter { it != id }

    /** The person that holds [eventId] (an event can be a birthday, a memorial, or the anniversary of a couple). */
    fun personOfEvent(eventId: Long): TreePerson? = people.values.firstOrNull { eventId in it.eventIds }

    /** Everyone above [id] (parents, their parents...), nearest first. */
    fun ancestors(id: Long): List<Long> = walk(id, parentsOf)

    fun descendants(id: Long): List<Long> = walk(id, childrenOf)

    private fun walk(start: Long, next: Map<Long, List<Long>>): List<Long> {
        val seen = LinkedHashSet<Long>()
        var level = listOf(start)
        while (level.isNotEmpty() && seen.size <= people.size) {
            level = level.flatMap { next[it].orEmpty() }.filter { it != start && seen.add(it) }
        }
        return seen.toList()
    }

    /** What [other] is to [from], by the shortest recognisable path (parent, grandchild, cousin, in-law...). */
    fun relationOf(from: Long, other: Long): Relation {
        if (from == other) return Relation.SELF
        var frontier = listOf(from to emptyList<Step>())
        val seen = hashSetOf(from)
        repeat(MAX_STEPS) {
            val next = ArrayList<Pair<Long, List<Step>>>()
            for ((at, path) in frontier) {
                val moves = parentsOf[at].orEmpty().map { it to Step.UP } + childrenOf[at].orEmpty().map { it to Step.DOWN } + spousesOf[at].orEmpty().map { it to Step.SPOUSE }
                for ((to, step) in moves) {
                    val p = path + step
                    if (to == other) recognise(p)?.let { return it }
                    if (seen.add(to)) next += to to p
                }
            }
            frontier = next
        }
        return Relation.OTHER
    }

    private enum class Step { UP, DOWN, SPOUSE }

    private fun recognise(p: List<Step>): Relation? = when (p) {
        listOf(Step.UP) -> Relation.PARENT
        listOf(Step.DOWN) -> Relation.CHILD
        listOf(Step.SPOUSE) -> Relation.SPOUSE
        listOf(Step.UP, Step.DOWN) -> Relation.SIBLING
        listOf(Step.UP, Step.UP) -> Relation.GRANDPARENT
        listOf(Step.DOWN, Step.DOWN) -> Relation.GRANDCHILD
        listOf(Step.UP, Step.UP, Step.UP) -> Relation.GREAT_GRANDPARENT
        listOf(Step.DOWN, Step.DOWN, Step.DOWN) -> Relation.GREAT_GRANDCHILD
        listOf(Step.UP, Step.UP, Step.DOWN) -> Relation.UNCLE_AUNT
        listOf(Step.UP, Step.DOWN, Step.DOWN) -> Relation.NIECE_NEPHEW
        listOf(Step.UP, Step.UP, Step.DOWN, Step.DOWN) -> Relation.COUSIN
        listOf(Step.SPOUSE, Step.UP) -> Relation.PARENT_IN_LAW
        listOf(Step.DOWN, Step.SPOUSE) -> Relation.CHILD_IN_LAW
        listOf(Step.SPOUSE, Step.UP, Step.DOWN), listOf(Step.UP, Step.DOWN, Step.SPOUSE) -> Relation.SIBLING_IN_LAW
        else -> null
    }

    companion object {
        private const val MAX_STEPS = 5

        /** Event types that stand for a person. */
        val PERSON_TYPES = setOf(EventType.BIRTHDAY, EventType.YAHRZEIT, EventType.BAR_BAT_MITZVAH)

        fun build(events: List<SpecialEvent>, links: List<PersonLink>): FamilyGraph {
            val byId = events.associateBy { it.id }
            val valid = links.map { it.normalized() }.filter { it.fromId != it.toId && it.fromId in byId && it.toId in byId }.distinct()
            // Union of the SAME links: each event maps to the lowest event id of its person.
            val rep = HashMap<Long, Long>()
            fun find(x: Long): Long {
                var r = x
                while (rep[r] != null && rep[r] != r) r = rep.getValue(r)
                return r
            }
            valid.filter { it.kind == LinkKind.SAME }.forEach { l ->
                val a = find(l.fromId)
                val b = find(l.toId)
                if (a != b) rep[maxOf(a, b)] = minOf(a, b)
            }
            val inTree = valid.filter { it.kind != LinkKind.SAME }.flatMap { listOf(it.fromId, it.toId) }.toSet() +
                valid.filter { it.kind == LinkKind.SAME }.flatMap { listOf(it.fromId, it.toId) }
            val groups = inTree.groupBy { find(it) }
            val people = LinkedHashMap<Long, TreePerson>()
            for ((id, members) in groups.toSortedMap()) {
                val evs = members.sorted().mapNotNull { byId[it] }
                val birthday = evs.firstOrNull { it.type == EventType.BIRTHDAY || it.type == EventType.BAR_BAT_MITZVAH }
                val memorial = evs.firstOrNull { it.type == EventType.YAHRZEIT }
                val main = birthday ?: memorial ?: evs.first()
                people[id] = TreePerson(
                    id = id,
                    eventIds = evs.map { it.id },
                    name = (main.personName?.takeIf { it.isNotBlank() } ?: main.title),
                    gender = evs.firstNotNullOfOrNull { it.gender },
                    birth = birthday?.origin,
                    death = memorial?.origin,
                    openEventId = main.id,
                )
            }
            fun p(eventId: Long) = find(eventId).takeIf { it in people }
            val parents = LinkedHashMap<Long, MutableList<Long>>()
            val children = LinkedHashMap<Long, MutableList<Long>>()
            val couples = ArrayList<Couple>()
            for (l in valid) {
                val a = p(l.fromId) ?: continue
                val b = p(l.toId) ?: continue
                if (a == b) continue
                when (l.kind) {
                    LinkKind.PARENT -> {
                        if (a !in parents.getOrPut(b) { ArrayList() }) parents.getValue(b).add(a)
                        if (b !in children.getOrPut(a) { ArrayList() }) children.getValue(a).add(b)
                    }
                    LinkKind.SPOUSE -> if (couples.none { (it.a == a && it.b == b) || (it.a == b && it.b == a) }) {
                        val via = l.viaId?.let(byId::get)?.takeIf { it.type == EventType.ANNIVERSARY }
                        couples += Couple(minOf(a, b), maxOf(a, b), via?.origin, via?.id)
                    }
                    LinkKind.SAME -> Unit
                }
            }
            return FamilyGraph(people, parents, children, couples)
        }
    }
}
