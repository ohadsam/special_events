package com.ohadsam.specialevents.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ohadsam.specialevents.AppContainer
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.UpcomingItem
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.people.Person
import com.ohadsam.specialevents.domain.people.PersonCard
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PersonState(
    val loading: Boolean = true,
    val card: PersonCard? = null,
    /** The coming occurrence of each of the person's dates, by event id. */
    val next: Map<Long, UpcomingItem> = emptyMap(),
    /** Dates that are not on this card (offered by "add an existing date"). */
    val others: List<SpecialEvent> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val deleted: Boolean = false,
    /** The family ties of this person's dates, worded by the screen. */
    val ties: List<Tie> = emptyList(),
)

/** One family tie of the card: [mineIsFrom] = the card's date is the parent (PARENT) or the first of the pair. */
data class Tie(val kind: LinkKind, val otherName: String, val mineIsFrom: Boolean)

class PersonViewModel(private val container: AppContainer, private val personId: Long) : ViewModel() {
    val state: StateFlow<PersonState> = combine(container.people.cards, container.events.allEvents, container.settings.settings, container.family.links) { cards, events, settings, links ->
        val card = cards.firstOrNull { it.person.id == personId }
        if (card == null) {
            PersonState(loading = false, settings = settings, deleted = true)
        } else {
            val today = LocalDate.now()
            PersonState(
                loading = false,
                card = card,
                next = card.activeEvents.mapNotNull { e -> nextOf(e, today, settings)?.let { e.id to it } }.toMap(),
                others = events.filter { it.personId != personId && !it.archived }.sortedBy { it.title },
                settings = settings,
                ties = tiesOf(card, events, links),
            )
        }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PersonState())

    private fun tiesOf(card: PersonCard, events: List<SpecialEvent>, links: List<com.ohadsam.specialevents.domain.family.PersonLink>): List<Tie> {
        val mine = card.events.map { it.id }.toSet()
        val byId = events.associateBy { it.id }
        return links.filter { it.kind != LinkKind.SAME && (it.fromId in mine || it.toId in mine) && !(it.fromId in mine && it.toId in mine) }.mapNotNull { l ->
            val fromMe = l.fromId in mine
            val other = byId[if (fromMe) l.toId else l.fromId] ?: return@mapNotNull null
            Tie(l.kind, other.personName?.takeIf { it.isNotBlank() } ?: other.title, fromMe)
        }
    }

    fun save(person: Person) {
        viewModelScope.launch { container.people.save(person) }
    }

    fun delete(withDates: Boolean) {
        viewModelScope.launch { container.people.delete(personId, withDates) }
    }

    /** Puts an existing date of someone else (or of nobody) on this card. */
    fun addExisting(eventId: Long) {
        viewModelScope.launch { container.people.setPerson(eventId, personId) }
    }

    /** Takes a date off this card and gives it a card of its own. */
    fun splitOff(eventId: Long) {
        viewModelScope.launch { container.people.splitOff(eventId) }
    }

    class Factory(private val container: AppContainer, private val personId: Long) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PersonViewModel(container, personId) as T
    }
}

private const val STOP_TIMEOUT_MS = 5_000L
