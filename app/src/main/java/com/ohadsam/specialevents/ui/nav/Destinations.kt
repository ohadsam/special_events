package com.ohadsam.specialevents.ui.nav

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.ui.common.AppIcons

/** Bottom-bar destinations. Detail screens (logs, event, ...) are plain routes below. */
enum class TopLevel(val route: String, @StringRes val label: Int, val icon: ImageVector) {
    UPCOMING("upcoming", R.string.tab_upcoming, AppIcons.Upcoming),
    CALENDAR("calendar", R.string.tab_calendar, AppIcons.Calendar),
    PEOPLE("people", R.string.tab_people, AppIcons.People),
    SETTINGS("settings", R.string.tab_settings, AppIcons.Settings),
}

object Routes {
    const val LOGS = "logs"
    const val SEARCH = "search"
    const val REMINDER_HEALTH = "reminder_health"
    const val IMPORT_CONTACTS = "import_contacts"
    const val TEMPLATES = "templates"
    const val GUIDE = "guide?topic={topic}"

    fun guide(topic: String? = null) = "guide" + (topic?.let { "?topic=$it" } ?: "")
    const val SHARE = "share?ids={ids}"

    /** [ids] are preselected events; empty = the user picks. */
    fun share(ids: Collection<Long> = emptyList()) = "share" + if (ids.isEmpty()) "" else "?ids=" + ids.joinToString(",")
    const val PRINT = "print?event={event}&tree={tree}"
    const val PEOPLE = "people"
    const val PERSON = "person/{id}"

    fun person(id: Long) = "person/$id"
    const val FAMILY = "family?focus={focus}&add={add}"

    /** [eventId] centres the tree on that person (any of their events). */
    fun family(eventId: Long? = null, add: Boolean = false) = "family" + (eventId?.let { "?focus=$it" + if (add) "&add=true" else "" } ?: "")

    /** [eventId] opens the greeting card for that event. */
    fun print(eventId: Long? = null, tree: Boolean = false) = "print?event=${eventId ?: -1}&tree=$tree"
    const val GROUPS = "groups"
    const val GROUP_EDITOR = "group/{id}"

    fun group(id: Long) = "group/$id"
    const val CALENDAR_SYNC = "calendar_sync"
    const val YEAR_REVIEW = "year_review"
    const val BACKUP = "backup?uri={uri}"

    /** [uri] = a backup file to preview straight away (opened from outside the app). */
    fun backup(uri: String? = null) = "backup" + (uri?.let { "?uri=" + android.net.Uri.encode(it) } ?: "")
    const val GREETING = "greeting/{id}?day={day}&rule={rule}"

    /** [day] is the occurrence day (epoch day) to greet for; -1 = the next one. */
    fun greeting(id: Long, day: Long = -1L, rule: Long = -1L) = "greeting/$id?day=$day&rule=$rule"
    const val CHECKLIST = "checklist/{id}"

    fun checklist(id: Long) = "checklist/$id"
    const val EVENT_REMINDERS = "reminders/{id}"

    fun eventReminders(id: Long) = "reminders/$id"
    const val EDITOR = "editor/{id}?date={date}&person={person}"
    const val DETAIL = "event/{id}"

    /** [id] 0 = a new event. */
    fun editor(id: Long, date: java.time.LocalDate? = null, personId: Long? = null) =
        "editor/$id" + listOfNotNull(date?.let { "date=$it" }, personId?.let { "person=$it" }).let { if (it.isEmpty()) "" else "?" + it.joinToString("&") }

    fun detail(id: Long) = "event/$id"
}
