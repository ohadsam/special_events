package com.ohadsam.specialevents.domain.groups

/** Moving one group up or down in the list. Pure. */
object GroupOrder {
    /** [ids] with [id] moved by [delta] places (-1 = up); unchanged when it is already at the edge or not in the list. */
    fun move(ids: List<Long>, id: Long, delta: Int): List<Long> {
        val from = ids.indexOf(id)
        val to = from + delta
        if (from < 0 || to !in ids.indices) return ids
        return ids.toMutableList().also { it.add(to, it.removeAt(from)) }
    }
}
