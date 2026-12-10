package com.ohadsam.specialevents.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ohadsam.specialevents.AppContainer
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.TextSearch
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.family.FamilyLayout
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.family.TreeLayout
import com.ohadsam.specialevents.domain.family.TreeScope
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FamilyState(
    val loading: Boolean = true,
    val graph: FamilyGraph = FamilyGraph.build(emptyList(), emptyList()),
    val layout: TreeLayout = FamilyLayout.compute(FamilyGraph.build(emptyList(), emptyList())),
    /** The person the tree is centred on (an id of [FamilyGraph.people]); null = nobody chosen. */
    val focus: Long? = null,
    val scope: TreeScope = TreeScope.ALL,
    val query: String = "",
    val matches: Set<Long> = emptySet(),
    val events: List<SpecialEvent> = emptyList(),
    val links: List<PersonLink> = emptyList(),
    /** Events of people that are not in the tree yet. */
    val unlinked: List<SpecialEvent> = emptyList(),
    /** The event the screen was opened for when that person has no ties yet. */
    val pendingEvent: SpecialEvent? = null,
    val settings: AppSettings = AppSettings(),
    val today: LocalDate = LocalDate.now(),
)

class FamilyViewModel(private val container: AppContainer, private val initialEventId: Long?) : ViewModel() {
    private val focusEvent = MutableStateFlow(initialEventId)
    private val scope = MutableStateFlow(TreeScope.ALL)
    private val query = MutableStateFlow("")

    private data class Inputs(val events: List<SpecialEvent>, val links: List<PersonLink>, val settings: AppSettings)

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<FamilyState> = combine(
        combine(container.events.allEvents, container.family.links, container.settings.settings, ::Inputs),
        combine(focusEvent, scope, query) { f, sc, q -> Triple(f, sc, q) },
    ) { inputs, controls -> inputs to controls }
        .mapLatest { (inputs, controls) ->
            val (focus, sc, q) = controls
            val events = inputs.events.filter { !it.archived }
            val graph = FamilyGraph.build(events, inputs.links)
            val focusPerson = focus?.let { graph.personOfEvent(it)?.id }
            val layout = FamilyLayout.compute(graph, focusPerson, sc)
            val words = TextSearch.normalize(q)
            val matches = if (words.isBlank()) emptySet() else graph.people.values.filter { TextSearch.normalize(it.name).contains(words) }.map { it.id }.toSet()
            val inTree = graph.people.values.flatMap { it.eventIds }.toSet()
            FamilyState(
                loading = false,
                graph = graph,
                layout = layout,
                focus = focusPerson,
                scope = sc,
                query = q,
                matches = matches,
                events = events,
                links = inputs.links,
                unlinked = events.filter { it.type in FamilyGraph.PERSON_TYPES && it.id !in inTree },
                pendingEvent = focus?.takeIf { focusPerson == null }?.let { id -> events.firstOrNull { it.id == id } },
                settings = inputs.settings,
                today = LocalDate.now(),
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FamilyState())

    /** Centres the tree on a person by any of their events. */
    fun focusOn(eventId: Long?) {
        focusEvent.value = eventId
    }

    fun setScope(value: TreeScope) {
        scope.value = value
    }

    fun setQuery(text: String) {
        query.value = text
    }

    fun addLink(link: PersonLink) {
        viewModelScope.launch { container.family.add(link) }
    }

    fun removeLink(link: PersonLink) {
        viewModelScope.launch { container.family.remove(link) }
    }

    /** People events a new tie can point at (everyone who stands for a person, except the person themselves). */
    fun candidates(except: Set<Long>): List<SpecialEvent> = state.value.events.filter { it.type in FamilyGraph.PERSON_TYPES && it.id !in except }

    fun weddings(): List<SpecialEvent> = state.value.events.filter { it.type == EventType.ANNIVERSARY }

    class Factory(private val container: AppContainer, private val eventId: Long?) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FamilyViewModel(container, eventId) as T
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
