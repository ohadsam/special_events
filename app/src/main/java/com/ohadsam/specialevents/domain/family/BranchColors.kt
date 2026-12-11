package com.ohadsam.specialevents.domain.family

/**
 * One colour per family branch, so a printed tree shows at a glance who descends from whom. A branch is everyone who shares the same
 * top ancestor; someone who married in (no parents of their own) takes the colour of their spouse's branch. Pure.
 */
object BranchColors {
    val PALETTE = listOf("#4527A0", "#00796B", "#C2185B", "#EF6C00", "#1565C0", "#558B2F", "#6D4C41", "#AD1457")

    fun assign(graph: FamilyGraph): Map<Long, String> {
        fun rootOf(id: Long): Long {
            var at = id
            val seen = HashSet<Long>()
            while (seen.add(at)) at = graph.parentsOf[at]?.minOrNull() ?: break
            return at
        }
        val rootOfPerson = graph.people.keys.associateWith { id ->
            if (graph.parentsOf[id].isNullOrEmpty()) {
                // A person who married in belongs to the spouse's branch (when the spouse has a known family).
                val spouses = graph.spousesOf[id].orEmpty()
                // Two top ancestors who are a couple share one branch, named by the smaller id.
                spouses.firstOrNull { !graph.parentsOf[it].isNullOrEmpty() }?.let(::rootOf) ?: (spouses + id).minOrNull() ?: id
            } else {
                rootOf(id)
            }
        }
        // Colours follow the sorted root ids, so they do not change from one print to the next.
        val order = rootOfPerson.values.distinct().sorted()
        return rootOfPerson.mapValues { (_, root) -> PALETTE[order.indexOf(root) % PALETTE.size] }
    }
}
