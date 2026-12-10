package com.ohadsam.specialevents.domain.family

/** What part of the tree is drawn around the focused person. */
enum class TreeScope { ALL, ANCESTORS, DESCENDANTS }

data class Pt(val x: Float, val y: Float)

data class PlacedPerson(val person: TreePerson, val x: Float, val y: Float, val generation: Int)

enum class EdgeKind { SPOUSE, CHILD }

/** A line of the tree as a polyline; [label] sits on the middle of a spouse line (the wedding). [couple] is set on spouse lines. */
data class LayoutEdge(val kind: EdgeKind, val points: List<Pt>, val couple: Couple? = null)

data class TreeLayout(val nodes: List<PlacedPerson>, val edges: List<LayoutEdge>, val width: Float, val height: Float, val nodeWidth: Float, val nodeHeight: Float) {
    /** The same tree flipped left-to-right: for right-to-left readers the eldest sibling sits on the right. */
    fun mirrored(): TreeLayout = copy(
        nodes = nodes.map { it.copy(x = width - it.x - nodeWidth) },
        edges = edges.map { e -> e.copy(points = e.points.map { Pt(width - it.x, it.y) }) },
    )

    fun nodeAt(x: Float, y: Float): PlacedPerson? = nodes.firstOrNull { x >= it.x && x <= it.x + nodeWidth && y >= it.y && y <= it.y + nodeHeight }

    fun nodeOf(personId: Long): PlacedPerson? = nodes.firstOrNull { it.person.id == personId }
}

/**
 * Lays the tree out in rows by generation: couples side by side, children centred under their parents, branches kept apart.
 * Pure geometry in "tree units" (the renderers scale them). Not a perfect tidy-tree, but stable, readable and fast for family sizes.
 */
object FamilyLayout {
    const val NODE_W = 150f
    const val NODE_H = 78f
    private const val H_GAP = 28f
    private const val SPOUSE_GAP = 34f
    private const val V_GAP = 70f
    private const val MARGIN = 24f
    private const val PASSES = 4

    private class Slot(val people: List<Long>, var gen: Int) {
        var x = 0f
        fun width() = people.size * NODE_W + (people.size - 1) * SPOUSE_GAP
        fun center() = x + width() / 2f
    }

    fun compute(graph: FamilyGraph, focus: Long? = null, scope: TreeScope = TreeScope.ALL): TreeLayout {
        val visible = visibleIds(graph, focus, scope)
        if (visible.isEmpty()) return TreeLayout(emptyList(), emptyList(), 0f, 0f, NODE_W, NODE_H)
        val gen = generations(graph, visible)
        val units = makeUnits(graph, visible, gen)
        val unitOf = HashMap<Long, Slot>()
        units.forEach { u -> u.people.forEach { unitOf[it] = u } }
        val rows = units.groupBy { it.gen }.toSortedMap()
        // Initial order: by birth year then name, so the first pass is deterministic.
        rows.forEach { (_, list) -> list.sortedWith(compareBy({ birthKey(graph, it) }, { graph.people.getValue(it.people.first()).name })).forEachIndexed { i, u -> u.x = i * (u.width() + H_GAP) } }
        val ordered = rows.mapValues { (_, list) -> list.sortedBy { it.x }.toMutableList() }
        repeat(PASSES) {
            // Down: put each unit under the average of its parents; then up: over the average of its children.
            ordered.forEach { (g, list) ->
                if (g != ordered.keys.first()) reorderAndPack(list) { u -> parentCentre(graph, u, unitOf) }
            }
            ordered.entries.reversed().forEach { (g, list) ->
                if (g != ordered.keys.last()) reorderAndPack(list) { u -> childCentre(graph, u, unitOf) }
            }
        }
        // Keep everything inside the page: shift so the left-most unit starts at the margin.
        val minX = units.minOf { it.x }
        units.forEach { it.x = it.x - minX + MARGIN }
        val nodes = ArrayList<PlacedPerson>()
        val place = HashMap<Long, PlacedPerson>()
        for (u in units) {
            u.people.forEachIndexed { i, id ->
                val pp = PlacedPerson(graph.people.getValue(id), u.x + i * (NODE_W + SPOUSE_GAP), MARGIN + (u.gen - rows.firstKey()) * (NODE_H + V_GAP), u.gen)
                nodes += pp
                place[id] = pp
            }
        }
        val edges = ArrayList<LayoutEdge>()
        val anchors = HashMap<Set<Long>, Pt>()
        for (c in graph.couples) {
            val a = place[c.a] ?: continue
            val b = place[c.b] ?: continue
            if (a.generation != b.generation) continue
            val (l, r) = if (a.x <= b.x) a to b else b to a
            val y = l.y + NODE_H / 2f
            edges += LayoutEdge(EdgeKind.SPOUSE, listOf(Pt(l.x + NODE_W, y), Pt(r.x, y)), c)
            anchors[setOf(c.a, c.b)] = Pt((l.x + NODE_W + r.x) / 2f, y)
        }
        for ((childId, parentIds) in graph.parentsOf) {
            val child = place[childId] ?: continue
            val shown = parentIds.filter { it in place }
            if (shown.isEmpty()) continue
            // Parents that are a couple share one start point (the middle of their line); others each draw their own line.
            val groups = ArrayList<Pair<Pt, Float>>()
            val remaining = shown.toMutableList()
            while (remaining.isNotEmpty()) {
                val first = remaining.removeAt(0)
                val partner = remaining.firstOrNull { anchors.containsKey(setOf(first, it)) }
                if (partner != null) {
                    remaining.remove(partner)
                    val a = anchors.getValue(setOf(first, partner))
                    groups += Pt(a.x, a.y) to (place.getValue(first).y + NODE_H)
                } else {
                    val pp = place.getValue(first)
                    groups += Pt(pp.x + NODE_W / 2f, pp.y + NODE_H) to (pp.y + NODE_H)
                }
            }
            for ((start, parentBottom) in groups) {
                val childTop = child.y
                val midY = (parentBottom + childTop) / 2f
                val startY = if (start.y < parentBottom) start.y else parentBottom
                edges += LayoutEdge(EdgeKind.CHILD, listOf(Pt(start.x, startY), Pt(start.x, midY), Pt(child.x + NODE_W / 2f, midY), Pt(child.x + NODE_W / 2f, childTop)))
            }
        }
        val width = nodes.maxOf { it.x + NODE_W } + MARGIN
        val height = nodes.maxOf { it.y + NODE_H } + MARGIN
        return TreeLayout(nodes, edges, width, height, NODE_W, NODE_H)
    }

    private fun visibleIds(g: FamilyGraph, focus: Long?, scope: TreeScope): Set<Long> {
        if (focus == null || scope == TreeScope.ALL || focus !in g.people) return g.people.keys
        val core = when (scope) {
            TreeScope.ANCESTORS -> g.ancestors(focus)
            TreeScope.DESCENDANTS -> g.descendants(focus)
            TreeScope.ALL -> emptyList()
        } + focus
        // Spouses come along so couples stay whole.
        return (core + core.flatMap { g.spousesOf[it].orEmpty() }).toSet()
    }

    /** Generation numbers: no parents shown = 0, otherwise one below the lowest parent; spouses are brought to the same row. */
    private fun generations(g: FamilyGraph, ids: Set<Long>): Map<Long, Int> {
        val gen = HashMap<Long, Int>().apply { ids.forEach { put(it, 0) } }
        repeat(ids.size + 2) {
            var changed = false
            for (id in ids) {
                val parents = g.parentsOf[id].orEmpty().filter { it in ids }
                val want = if (parents.isEmpty()) 0 else parents.maxOf { gen.getValue(it) } + 1
                if (want > gen.getValue(id)) { gen[id] = want; changed = true }
            }
            for (c in g.couples) {
                if (c.a !in ids || c.b !in ids) continue
                val m = maxOf(gen.getValue(c.a), gen.getValue(c.b))
                if (gen.getValue(c.a) != m) { gen[c.a] = m; changed = true }
                if (gen.getValue(c.b) != m) { gen[c.b] = m; changed = true }
            }
            if (!changed) return gen
        }
        return gen
    }

    /** Spouses are one unit (shown side by side); everyone else is a unit of one. */
    private fun makeUnits(g: FamilyGraph, ids: Set<Long>, gen: Map<Long, Int>): List<Slot> {
        val done = HashSet<Long>()
        val out = ArrayList<Slot>()
        for (id in ids.sorted()) {
            if (!done.add(id)) continue
            val chain = arrayListOf(id)
            var next = g.spousesOf[id].orEmpty().firstOrNull { it in ids && it !in done && gen[it] == gen[id] }
            while (next != null && chain.size < MAX_CHAIN) {
                done.add(next)
                chain += next
                val last = next
                next = g.spousesOf[last].orEmpty().firstOrNull { it in ids && it !in done && gen[it] == gen[id] }
            }
            out += Slot(chain, gen.getValue(id))
        }
        return out
    }

    private const val MAX_CHAIN = 3

    private fun birthKey(g: FamilyGraph, u: Slot): Int = g.people.getValue(u.people.first()).birth?.year ?: Int.MAX_VALUE

    private fun parentCentre(g: FamilyGraph, u: Slot, unitOf: Map<Long, Slot>): Float? {
        val centres = u.people.flatMap { g.parentsOf[it].orEmpty() }.mapNotNull { unitOf[it]?.center() }
        return if (centres.isEmpty()) null else centres.average().toFloat()
    }

    private fun childCentre(g: FamilyGraph, u: Slot, unitOf: Map<Long, Slot>): Float? {
        val centres = u.people.flatMap { g.childrenOf[it].orEmpty() }.mapNotNull { unitOf[it]?.center() }
        return if (centres.isEmpty()) null else centres.average().toFloat()
    }

    /** Sort a row by where its units want to be (units with no wish keep their place) and pack them left to right without overlap. */
    private fun reorderAndPack(row: MutableList<Slot>, wish: (Slot) -> Float?) {
        val wanted = row.associateWith { u -> wish(u)?.let { it - u.width() / 2f } ?: u.x }
        row.sortWith(compareBy({ wanted.getValue(it) }, { it.people.first() }))
        var right = Float.NEGATIVE_INFINITY
        for (u in row) {
            u.x = maxOf(wanted.getValue(u), right + H_GAP)
            right = u.x + u.width()
        }
    }
}
