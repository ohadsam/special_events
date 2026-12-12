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
import com.ohadsam.specialevents.domain.family.GedcomImport
import com.ohadsam.specialevents.domain.family.LinkCandidate
import com.ohadsam.specialevents.domain.family.LinkSuggester
import com.ohadsam.specialevents.domain.family.LinkSuggestion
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
import kotlinx.coroutines.withContext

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
    /** Every tie the app can suggest now (also shown as a count in the toolbar). */
    val suggestions: List<LinkSuggestion> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val today: LocalDate = LocalDate.now(),
)

class FamilyViewModel(private val container: AppContainer, private val initialEventId: Long?) : ViewModel() {
    /** The event the screen was opened for (null = no one in particular). */
    val initialFocus: Long? get() = initialEventId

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
                suggestions = LinkSuggester.all(graph, events, dismissedOf(inputs.settings)),
                settings = inputs.settings,
                today = LocalDate.now(),
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), FamilyState())

    /** The outcome of the last GEDCOM import, shown once; [GedcomOutcome.result] is null when the file could not be read. */
    private val _imported = MutableStateFlow<GedcomOutcome?>(null)
    val imported: StateFlow<GedcomOutcome?> = _imported

    fun importShown() {
        _imported.value = null
    }

    /** Reads a GEDCOM file the user picked and adds its people, dates and ties (nothing is changed when the file holds no people). */
    fun importGedcom(uri: android.net.Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching { container.appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(MAX_GEDCOM_CHARS) } }.getOrNull()
            }
            val data = text?.let { GedcomImport.parse(it) }
            _imported.value = if (data == null || data.people.isEmpty()) GedcomOutcome(null) else GedcomOutcome(runCatching { container.gedcomImporter.import(data) }.getOrNull())
        }
    }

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

    /** Suggestions that follow from the tie just added (parents of the partner's children, ...), shown once to tick which to keep. */
    private val _proposal = MutableStateFlow<List<LinkSuggestion>>(emptyList())
    val proposal: StateFlow<List<LinkSuggestion>> = _proposal

    fun addLink(link: PersonLink) {
        val s = state.value
        viewModelScope.launch {
            container.family.add(link)
            val dismissed = dismissedOf(s.settings)
            val after = FamilyGraph.build(s.events, s.links + link.normalized())
            _proposal.value = withContext(Dispatchers.Default) { LinkSuggester.newlyPossible(s.graph, after, s.events, dismissed) }
        }
    }

    fun closeProposal() {
        _proposal.value = emptyList()
    }

    /** Saves the ticked suggestions as ties. */
    fun applySuggestions(chosen: List<LinkSuggestion>) {
        if (chosen.isEmpty()) return
        viewModelScope.launch { container.family.addAll(chosen.map { it.link }) }
    }

    /** Hides suggestions the user does not want, so they are not offered again. */
    fun dismissSuggestions(hidden: List<LinkSuggestion>) {
        if (hidden.isEmpty()) return
        viewModelScope.launch {
            container.settings.update { it.copy(dismissedLinkSuggestions = (dismissedOf(it) + hidden.map { h -> h.key }).joinToString(",")) }
        }
    }

    private fun dismissedOf(settings: AppSettings): Set<String> = settings.dismissedLinkSuggestions.split(",").filter { it.isNotBlank() }.toSet()

    /** Everyone a written tie ("אמא של דנה") can name. */
    fun linkCandidates(except: Set<Long>): List<LinkCandidate> = candidates(except).map { LinkCandidate(it.id, it.personName?.takeIf { n -> n.isNotBlank() } ?: it.title) }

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
        const val MAX_GEDCOM_CHARS = 10_000_000
    }
}

/** [result] = what was added; null = nothing could be read from the file. */
data class GedcomOutcome(val result: com.ohadsam.specialevents.data.GedcomResult?)
