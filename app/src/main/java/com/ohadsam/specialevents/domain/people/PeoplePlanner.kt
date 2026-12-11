package com.ohadsam.specialevents.domain.people

import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.TextSearch
import com.ohadsam.specialevents.domain.family.FamilyGraph

/** A card the planner wants created, with the dates that go onto it. */
data class NewPerson(val person: Person, val eventIds: List<Long>)

/** What automatic recognition would change: dates to attach to existing cards, and new cards (with their dates) to create. */
data class PeoplePlan(val attach: Map<Long, Long>, val create: List<NewPerson>) {
    val isEmpty: Boolean get() = attach.isEmpty() && create.isEmpty()
}

/**
 * Recognises which dates belong to the same person: a linked address-book contact first, otherwise the same name (ignoring
 * niqqud, quotes and case). Pure; nothing here touches storage.
 */
object PeoplePlanner {
    /** The person a date is about: its person name, or (for birthdays, memorials, bar/bat mitzvahs) its title. */
    fun nameOf(e: SpecialEvent): String? = (e.personName ?: e.title.takeIf { e.type in FamilyGraph.PERSON_TYPES })?.trim()?.takeIf { it.isNotEmpty() }

    fun plan(events: List<SpecialEvent>, people: List<Person>): PeoplePlan {
        val known = people.map { it.id }.toHashSet()
        val byLookup = HashMap<String, Long>()
        val byName = HashMap<String, Long>()
        people.forEach { p ->
            p.contactLookupUri?.let { byLookup.putIfAbsent(it, p.id) }
            byName.putIfAbsent(TextSearch.normalize(p.name), p.id)
        }
        val attach = LinkedHashMap<Long, Long>()
        val drafts = ArrayList<Draft>()
        val draftByName = HashMap<String, Draft>()
        val draftByLookup = HashMap<String, Draft>()
        for (e in events.sortedBy { it.id }) {
            if (e.personId == PersonCard.NONE || (e.personId != null && e.personId in known)) continue
            val name = nameOf(e) ?: continue
            val key = TextSearch.normalize(name)
            val existing = e.contactLookupUri?.let(byLookup::get) ?: byName[key]
            if (existing != null) {
                attach[e.id] = existing
                continue
            }
            val d = e.contactLookupUri?.let(draftByLookup::get) ?: draftByName[key] ?: Draft(name).also {
                drafts += it
                draftByName[key] = it
            }
            d.ids += e.id
            d.gender = d.gender ?: e.gender
            d.phone = d.phone ?: e.contactPhone
            d.email = d.email ?: e.contactEmail
            d.relation = d.relation ?: e.relation
            if (d.lookup == null && e.contactLookupUri != null) d.lookup = e.contactLookupUri
            e.contactLookupUri?.let { draftByLookup.putIfAbsent(it, d) }
        }
        return PeoplePlan(attach, drafts.map { NewPerson(Person(name = it.name, gender = it.gender, phone = it.phone, email = it.email, contactLookupUri = it.lookup, relation = it.relation), it.ids) })
    }

    /** Cards for everyone, newest dates last; [people] without dates are kept. */
    fun cards(events: List<SpecialEvent>, people: List<Person>): List<PersonCard> {
        val byPerson = events.filter { it.personId != null }.groupBy { it.personId }
        return people.map { PersonCard(it, byPerson[it.id].orEmpty().sortedBy { e -> e.id }) }
    }

    private class Draft(val name: String) {
        val ids = ArrayList<Long>()
        var gender: Gender? = null
        var phone: String? = null
        var email: String? = null
        var lookup: String? = null
        var relation: String? = null
    }
}
