package com.ohadsam.specialevents.data

import androidx.room.withTransaction
import com.ohadsam.specialevents.contacts.PhotoStore
import com.ohadsam.specialevents.data.db.AppDatabase
import com.ohadsam.specialevents.domain.TextSearch
import com.ohadsam.specialevents.domain.backup.BackupData
import com.ohadsam.specialevents.domain.backup.BackupPlanner
import com.ohadsam.specialevents.domain.backup.ImportMode
import com.ohadsam.specialevents.domain.backup.ImportPreview
import com.ohadsam.specialevents.domain.people.PersonCard
import kotlinx.coroutines.flow.first

/** Reads everything for a backup and writes an imported backup back, all-or-nothing. */
class BackupRepository(
    private val db: AppDatabase,
    private val events: EventRepository,
    private val reminders: ReminderRepository,
    private val checklists: ChecklistRepository,
    private val greetings: GreetingRepository,
    private val groups: GroupRepository,
    private val family: FamilyRepository,
    private val people: PeopleRepository,
) {
    suspend fun snapshot(): BackupData = BackupData(
        events = events.allEvents.first(),
        rules = reminders.snapshot(),
        checklist = checklists.snapshot(),
        templates = greetings.customTemplates.first(),
        groups = groups.snapshot().first,
        members = groups.snapshot().second.map { it.eventId to it.groupId },
        links = family.snapshot(),
        people = people.snapshot(),
    )

    suspend fun preview(incoming: BackupData, mode: ImportMode): ImportPreview =
        BackupPlanner.preview(events.allEvents.first(), greetings.customTemplates.first(), incoming, mode)

    /** Returns how many events were added ([defaultReminders]: give events that came without any the standard reminders of their type). In [ImportMode.REPLACE] the current events (and their reminders and checklists) are removed first. */
    suspend fun import(incoming: BackupData, mode: ImportMode, defaultReminders: Boolean = false): Int {
        val replacedPhotos = ArrayList<String?>()
        val added = importInTransaction(incoming, mode, defaultReminders, replacedPhotos)
        // Files go only after the database change is committed: a rolled-back import must not lose photos.
        replacedPhotos.forEach(PhotoStore::delete)
        return added
    }

    private suspend fun importInTransaction(incoming: BackupData, mode: ImportMode, defaultReminders: Boolean, replacedPhotos: MutableList<String?>): Int = db.withTransaction {
        val current = events.allEvents.first()
        if (mode == ImportMode.REPLACE) {
            current.forEach {
                events.delete(it.id)
                replacedPhotos += it.photoUri
            }
            replacedPhotos += people.deleteAll()
        }
        val known = if (mode == ImportMode.REPLACE) HashSet<String>() else current.map(BackupPlanner::key).toHashSet()
        val personIds = people.importAll(incoming.people)
        val idMap = HashMap<Long, Long>()
        var added = 0
        for (event in incoming.events) {
            if (!known.add(BackupPlanner.key(event))) continue
            val newId = events.save(event.copy(id = 0, photoUri = null, contactLookupUri = null, personId = event.personId?.let { if (it == PersonCard.NONE) it else personIds[it] }))
            idMap[event.id] = newId
            // Events that arrive without reminders (a spreadsheet, or a share without them) start with the usual ones for their type.
            if (defaultReminders && incoming.rules.none { it.eventId == event.id }) reminders.addDefaults(newId, event.type)
            added++
        }
        val groupIds = importGroups(incoming, idMap)
        incoming.rules.forEach { r ->
            idMap[r.eventId]?.let { reminders.save(r.copy(id = 0, eventId = it, toGroupIds = r.toGroupIds.mapNotNull(groupIds::get).toSet())) }
        }
        incoming.checklist.forEach { i -> idMap[i.eventId]?.let { checklists.save(i.copy(id = 0, eventId = it)) } }
        importTemplates(incoming, groupIds)
        // Family ties follow their events to the new ids; a tie whose event was not added (a duplicate) is dropped.
        family.addAll(incoming.links.mapNotNull { l -> idMap[l.fromId]?.let { f -> idMap[l.toId]?.let { t -> l.copy(fromId = f, toId = t, viaId = l.viaId?.let(idMap::get)) } } })
        // Dates that arrived without a card (an older backup, a spreadsheet, a share) are recognised by name.
        people.sync()
        added
    }

    /** Groups are matched to existing ones by their built-in key or name; members are linked only for events that were added. */
    private suspend fun importGroups(incoming: BackupData, eventIds: Map<Long, Long>): Map<Long, Long> {
        if (incoming.groups.isEmpty()) return emptyMap()
        val existing = groups.groups.first()
        val byKey = existing.mapNotNull { g -> g.builtInKey?.let { it to g.id } }.toMap()
        val byName = existing.associate { TextSearch.normalize(it.name) to it.id }
        val groupIds = HashMap<Long, Long>()
        for (g in incoming.groups) {
            groupIds[g.id] = g.builtInKey?.let(byKey::get) ?: byName[TextSearch.normalize(g.name)] ?: groups.save(g.copy(id = 0, defaultTemplateId = null))
        }
        groups.addMembers(incoming.members.mapNotNull { (e, g) -> eventIds[e]?.let { ne -> groupIds[g]?.let { ng -> ne to ng } } })
        return groupIds
    }

    /** New templates are added (known ones skipped); the groups they were made for are translated to this device's group ids. */
    private suspend fun importTemplates(incoming: BackupData, groupIds: Map<Long, Long>) {
        val known = greetings.customTemplates.first().map(BackupPlanner::templateKey).toHashSet()
        incoming.templates.forEach { t ->
            if (known.add(BackupPlanner.templateKey(t))) greetings.saveTemplate(t.copy(id = 0, groupIds = t.groupIds.mapNotNull(groupIds::get).toSet()))
        }
    }
}
