package com.ohadsam.specialevents.domain.people

import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.TextSearch

/** A person's dates found among a list of events; [name] is null for a date that names nobody. */
data class PersonGroup(val name: String?, val events: List<SpecialEvent>)

/** Puts events of the same person together (by name, as the card recognition does) so a picker can select a whole person at once. */
object PersonGroups {
    fun of(events: List<SpecialEvent>): List<PersonGroup> {
        val order = LinkedHashMap<String, MutableList<SpecialEvent>>()
        val names = HashMap<String, String?>()
        for (e in events) {
            val name = PeoplePlanner.nameOf(e)
            val key = if (name == null) "#${e.id}" else "n:" + TextSearch.normalize(name)
            order.getOrPut(key) { ArrayList() }.add(e)
            names.putIfAbsent(key, name)
        }
        return order.map { (key, list) -> PersonGroup(names[key], list) }
    }
}
