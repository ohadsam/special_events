package com.ohadsam.specialevents.domain.people

import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.SpecialEvent

/** A person card. Their dates are the events whose `personId` is [id]; contact details may also be filled in from those events (see [PersonCard]). */
data class Person(
    val id: Long = 0,
    val name: String,
    val gender: Gender? = null,
    val phone: String? = null,
    val email: String? = null,
    val contactLookupUri: String? = null,
    /** The card's own picture (a file of its own); the avatar falls back to a photo of one of the dates. */
    val photoUri: String? = null,
    val relation: String? = null,
    val notes: String? = null,
    val createdAt: Long = 0,
)

/** A person together with all their dates (archived ones included, sorted by id). Contact details fall back to the dates' own. */
data class PersonCard(val person: Person, val events: List<SpecialEvent>) {
    val name: String get() = person.name
    val phone: String? get() = person.phone ?: events.firstNotNullOfOrNull { it.contactPhone }
    val email: String? get() = person.email ?: events.firstNotNullOfOrNull { it.contactEmail }
    val lookupUri: String? get() = person.contactLookupUri ?: events.firstNotNullOfOrNull { it.contactLookupUri }
    val photoUri: String? get() = person.photoUri ?: events.firstNotNullOfOrNull { it.photoUri }
    val gender: Gender? get() = person.gender ?: events.firstNotNullOfOrNull { it.gender }
    val activeEvents: List<SpecialEvent> get() = events.filter { !it.archived }

    companion object {
        /** `SpecialEvent.personId` of a date the user took off its card: automatic recognition leaves it alone. */
        const val NONE = -1L
    }
}
