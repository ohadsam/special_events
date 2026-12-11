package com.ohadsam.specialevents.data

import androidx.room.withTransaction
import com.ohadsam.specialevents.calendar.CalendarBasis
import com.ohadsam.specialevents.calendar.HebrewCalendar
import com.ohadsam.specialevents.calendar.OriginDate
import com.ohadsam.specialevents.data.db.AppDatabase
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.backup.BackupPlanner
import com.ohadsam.specialevents.domain.family.GedcomData
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.PersonLink
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** What a GEDCOM import added. [skippedPeople] had no usable birth or death date, so there is nothing to remind about. */
data class GedcomResult(val people: Int, val events: Int, val links: Int, val skippedPeople: Int, val unusableDates: Int)

/**
 * Turns a parsed GEDCOM file into the app's own data: a birthday and a memorial per person, a wedding anniversary per couple, and the
 * family-tree ties between them. Dates that already exist (same type, name and day) are reused, never duplicated.
 */
class GedcomImporter(
    private val db: AppDatabase,
    private val events: EventRepository,
    private val family: FamilyRepository,
    private val reminders: ReminderRepository,
    private val people: PeopleRepository,
) {
    suspend fun import(data: GedcomData): GedcomResult = db.withTransaction {
        val known = events.allEvents.first().associate { BackupPlanner.key(it) to it.id }.toMutableMap()
        var added = 0
        suspend fun ensure(event: SpecialEvent): Long = known[BackupPlanner.key(event)] ?: events.save(event).also {
            known[BackupPlanner.key(event)] = it
            reminders.addDefaults(it, event.type)
            added++
        }
        val primary = HashMap<String, Long>()
        val names = HashMap<String, String>()
        var peopleCount = 0
        var skipped = 0
        val links = ArrayList<PersonLink>()
        for (p in data.people) {
            val birth = p.birth?.let { ensure(personEvent(EventType.BIRTHDAY, p.name, p.gender, gregorian(it))) }
            val death = p.death?.let { ensure(personEvent(EventType.YAHRZEIT, p.name, p.gender, hebrew(it))) }
            val first = birth ?: death
            if (first == null) {
                skipped++
                continue
            }
            peopleCount++
            primary[p.xref] = first
            names[p.xref] = p.name
            if (birth != null && death != null) links += PersonLink(birth, death, LinkKind.SAME)
        }
        for (f in data.families) {
            val h = f.husband?.let(primary::get)
            val w = f.wife?.let(primary::get)
            var wedding: Long? = null
            if (h != null && w != null) {
                wedding = f.marriage?.let { ensure(SpecialEvent(type = EventType.ANNIVERSARY, title = "${names[f.husband]} ו${names[f.wife]}", origin = gregorian(it))) }
                links += PersonLink(h, w, LinkKind.SPOUSE, wedding)
            }
            for (child in f.children.mapNotNull(primary::get)) {
                if (h != null) links += PersonLink(h, child, LinkKind.PARENT, w)
                if (w != null) links += PersonLink(w, child, LinkKind.PARENT, h)
            }
        }
        family.addAll(links)
        people.sync()
        GedcomResult(peopleCount, added, links.size, skipped, data.unusableDates)
    }

    private fun personEvent(type: EventType, name: String, gender: com.ohadsam.specialevents.domain.Gender?, origin: OriginDate) =
        SpecialEvent(type = type, title = name, personName = name, gender = gender, origin = origin)

    private fun gregorian(d: LocalDate) = OriginDate(CalendarBasis.GREGORIAN, d.year, d.monthValue, d.dayOfMonth)

    /** A memorial follows the Hebrew calendar (the app's default for it), so the civil date of death is converted once. */
    private fun hebrew(d: LocalDate): OriginDate = HebrewCalendar.fromLocalDate(d).let { OriginDate(CalendarBasis.HEBREW, it.year, it.month, it.day) }
}
