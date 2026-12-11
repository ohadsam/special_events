package com.ohadsam.specialevents.data

import androidx.room.withTransaction
import com.ohadsam.specialevents.contacts.PhotoStore
import com.ohadsam.specialevents.data.db.AppDatabase
import com.ohadsam.specialevents.data.db.PersonEntity
import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.TextSearch
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.people.PeoplePlanner
import com.ohadsam.specialevents.domain.people.Person
import com.ohadsam.specialevents.domain.people.PersonCard
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Person cards: who is who, which dates belong to whom, and the contact details kept once for all of a person's dates. */
class PeopleRepository(private val db: AppDatabase, private val events: EventRepository, private val clock: Clock = Clock.systemUTC()) {
    private val dao = db.peopleDao()
    private val eventDao = db.eventDao()

    val people: Flow<List<Person>> = dao.observeAll().map { rows -> rows.map(::toDomain) }

    val cards: Flow<List<PersonCard>> = combine(people, events.allEvents) { p, e -> PeoplePlanner.cards(e, p) }

    suspend fun snapshot(): List<Person> = people.first()

    suspend fun get(id: Long): Person? = dao.get(id)?.let(::toDomain)

    /** Recognises dates that belong together and puts them on cards (creating cards as needed). Returns how many dates were placed. Safe to repeat. */
    suspend fun sync(): Int = db.withTransaction {
        val plan = PeoplePlanner.plan(events.allEvents.first(), snapshot())
        plan.attach.forEach { (eventId, personId) -> eventDao.setPerson(eventId, personId) }
        val now = clock.millis()
        plan.create.forEach { n ->
            val id = dao.insert(toEntity(n.person.copy(createdAt = now)))
            n.eventIds.forEach { eventDao.setPerson(it, id) }
        }
        plan.attach.size + plan.create.sumOf { it.eventIds.size }
    }

    /** Inserts (id == 0) or updates a card. Changed contact details and a new name are carried over to the card's dates, so greetings and reminders follow. */
    suspend fun save(person: Person): Long = db.withTransaction {
        val clean = person.copy(name = person.name.trim())
        if (clean.id == 0L) return@withTransaction dao.insert(toEntity(clean.copy(createdAt = clock.millis())))
        val old = dao.get(clean.id)?.let(::toDomain)
        dao.update(toEntity(clean.copy(createdAt = old?.createdAt ?: clock.millis())))
        propagate(old, clean)
        clean.id
    }

    private suspend fun propagate(old: Person?, p: Person) {
        events.allEvents.first().filter { it.personId == p.id }.forEach { e ->
            var u = e
            if (e.type in FamilyGraph.PERSON_TYPES && old != null && old.name != p.name) {
                u = u.copy(personName = p.name, title = if (e.title.trim() == old.name.trim()) p.name else e.title)
            }
            if (old == null || old.phone != p.phone) u = u.copy(contactPhone = p.phone)
            if (old == null || old.email != p.email) u = u.copy(contactEmail = p.email)
            if (old == null || old.contactLookupUri != p.contactLookupUri) u = u.copy(contactLookupUri = p.contactLookupUri)
            if (p.gender != null && e.type in FamilyGraph.PERSON_TYPES && e.gender != p.gender) u = u.copy(gender = p.gender)
            if (u != e) events.save(u)
        }
    }

    /** Puts a date on a card (null = on none; it is then left alone by the automatic recognition). */
    suspend fun setPerson(eventId: Long, personId: Long?) = eventDao.setPerson(eventId, personId ?: PersonCard.NONE)

    /** Gives a date a card of its own (e.g. a different person with the same name). */
    suspend fun splitOff(eventId: Long): Long = db.withTransaction {
        val e = events.get(eventId) ?: return@withTransaction 0L
        val id = dao.insert(
            toEntity(Person(name = PeoplePlanner.nameOf(e) ?: e.title, gender = e.gender, phone = e.contactPhone, email = e.contactEmail, contactLookupUri = e.contactLookupUri, relation = e.relation, createdAt = clock.millis())),
        )
        eventDao.setPerson(eventId, id)
        id
    }

    /** Removes the card. The dates stay (with [withEvents] they go too) and are not turned into a new card again. */
    suspend fun delete(id: Long, withEvents: Boolean = false) {
        val photos = ArrayList<String?>()
        db.withTransaction {
            val linked = events.allEvents.first().filter { it.personId == id }
            if (withEvents) {
                linked.forEach {
                    photos += it.photoUri
                    events.delete(it.id)
                }
            } else {
                linked.forEach { eventDao.setPerson(it.id, PersonCard.NONE) }
            }
            photos += dao.get(id)?.photoUri
            dao.delete(id)
        }
        photos.forEach(PhotoStore::delete)
    }

    /** Backup import: cards are matched by name with the ones already here; returns file id -> local id. */
    suspend fun importAll(incoming: List<Person>, photoFor: (Long) -> String? = { null }): Map<Long, Long> = db.withTransaction {
        val byName = snapshot().associate { TextSearch.normalize(it.name) to it.id }.toMutableMap()
        val map = HashMap<Long, Long>()
        incoming.forEach { p ->
            val key = TextSearch.normalize(p.name)
            map[p.id] = byName[key] ?: dao.insert(toEntity(p.copy(id = 0, photoUri = photoFor(p.id), contactLookupUri = null, createdAt = clock.millis()))).also { byName[key] = it }
        }
        map
    }

    /** Removes every card; returns their own photo files for the caller to delete once its transaction is committed. */
    suspend fun deleteAll(): List<String?> = db.withTransaction {
        val rows = snapshot()
        rows.forEach { dao.delete(it.id) }
        rows.map { it.photoUri }
    }

    private fun toDomain(e: PersonEntity) = Person(
        id = e.id,
        name = e.name,
        gender = e.gender?.let { g -> Gender.entries.firstOrNull { it.name == g } },
        phone = e.phone,
        email = e.email,
        contactLookupUri = e.contactLookupUri,
        photoUri = e.photoUri,
        relation = e.relation,
        notes = e.notes,
        createdAt = e.createdAt,
    )

    private fun toEntity(p: Person) = PersonEntity(p.id, p.name, p.gender?.name, p.phone, p.email, p.contactLookupUri, p.photoUri, p.relation, p.notes, p.createdAt)
}
