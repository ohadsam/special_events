package com.ohadsam.specialevents.ui.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ohadsam.specialevents.AppContainer
import com.ohadsam.specialevents.contacts.ContactsReader
import com.ohadsam.specialevents.contacts.PhotoStore
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.domain.EventTimeline
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.TextSearch
import com.ohadsam.specialevents.domain.UpcomingItem
import com.ohadsam.specialevents.domain.people.Person
import com.ohadsam.specialevents.domain.people.PersonCard
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PeopleView { CARDS, DATES }

/** A card with its soonest coming date, for sorting and for the line under the name. */
data class CardRow(val card: PersonCard, val next: UpcomingItem?)

/** One date of one person, for the "by date" view. */
data class DateRow(val card: PersonCard, val item: UpcomingItem)

data class PeopleState(
    val loading: Boolean = true,
    val view: PeopleView = PeopleView.CARDS,
    val query: String = "",
    val cards: List<CardRow> = emptyList(),
    val dates: List<DateRow> = emptyList(),
    /** Cards before filtering, to tell "nothing yet" from "nothing found". */
    val total: Int = 0,
    val settings: AppSettings = AppSettings(),
)

class PeopleViewModel(private val container: AppContainer) : ViewModel() {
    private val view = MutableStateFlow(PeopleView.CARDS)
    private val query = MutableStateFlow("")

    init {
        // Dates added since last time are put on cards (or get a new card) as soon as the screen opens.
        viewModelScope.launch { container.people.sync() }
    }

    val state: StateFlow<PeopleState> = combine(container.people.cards, container.settings.settings, view, query) { cards, settings, v, q ->
        val today = LocalDate.now()
        val rows = cards.map { c -> CardRow(c, c.activeEvents.mapNotNull { nextOf(it, today, settings) }.minByOrNull { it.daysUntil }) }
        val shown = rows.filter { matches(it.card, q) }
            .sortedWith(compareBy<CardRow> { it.next == null }.thenBy { it.next?.daysUntil ?: 0L }.thenBy { it.card.name })
        val dates = shown.flatMap { r -> r.card.activeEvents.mapNotNull { e -> nextOf(e, today, settings)?.let { DateRow(r.card, it) } } }.sortedBy { it.item.daysUntil }
        PeopleState(false, v, q, shown, dates, cards.size, settings)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PeopleState())

    fun setView(v: PeopleView) = view.update { v }

    fun setQuery(q: String) = query.update { q }

    fun save(person: Person) {
        viewModelScope.launch { container.people.save(person) }
    }

    /** Reads what the system contact picker returned and hands the useful parts to [onResult] on the main thread. */
    fun readContact(uri: android.net.Uri, onResult: (name: String, phone: String?, email: String?, lookup: String, photo: String?) -> Unit) {
        viewModelScope.launch {
            val picked = withContext(Dispatchers.IO) { ContactsReader(container.appContext.contentResolver).readPicked(uri) } ?: return@launch
            val photo = picked.photo?.let { withContext(Dispatchers.IO) { PhotoStore.save(container.appContext, it) } }
            onResult(picked.name, picked.phone, picked.email, picked.lookupUri, photo)
        }
    }

    private fun matches(c: PersonCard, q: String): Boolean {
        val key = TextSearch.normalize(q)
        if (key.isEmpty()) return true
        val hay = listOfNotNull(c.name, c.phone, c.email, c.person.relation, c.person.notes) + c.events.flatMap { listOfNotNull(it.title, it.notes) }
        return hay.any { TextSearch.normalize(it).contains(key) }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PeopleViewModel(container) as T
    }
}

internal fun nextOf(e: SpecialEvent, today: LocalDate, settings: AppSettings): UpcomingItem? = EventTimeline.forEvent(e, today, 1, settings.dateRules).firstOrNull()

private const val STOP_TIMEOUT_MS = 5_000L
