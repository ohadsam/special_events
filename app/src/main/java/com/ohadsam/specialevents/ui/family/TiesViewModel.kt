package com.ohadsam.specialevents.ui.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ohadsam.specialevents.AppContainer
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.family.LinkCandidate
import com.ohadsam.specialevents.domain.family.LinkSuggester
import com.ohadsam.specialevents.domain.family.LinkSuggestion
import com.ohadsam.specialevents.domain.family.PersonLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TiesData(val events: List<SpecialEvent> = emptyList(), val links: List<PersonLink> = emptyList(), val settings: AppSettings = AppSettings())

/**
 * Adding family ties from any screen (the tree, a person card, an event card): the people to choose from, saving several ties at once and the
 * follow-up suggestions ("the partner's children are probably yours too") shown right after. One place so every screen behaves the same.
 */
class TiesViewModel(private val container: AppContainer) : ViewModel() {
    val data: StateFlow<TiesData> = combine(container.events.allEvents, container.family.links, container.settings.settings, ::TiesData)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), TiesData())

    /** Suggestions that follow from the ties just added, shown once to tick which to keep. */
    private val _proposal = MutableStateFlow<List<LinkSuggestion>>(emptyList())
    val proposal: StateFlow<List<LinkSuggestion>> = _proposal

    /** The ids of every date of the person [eventId] stands for (the tie may sit on any of them). */
    fun sameAs(eventId: Long): Set<Long> {
        val d = data.value
        val graph = FamilyGraph.build(d.events.filter { !it.archived }, d.links)
        return setOf(eventId) + graph.personOfEvent(eventId)?.eventIds.orEmpty()
    }

    fun candidates(except: Set<Long>): List<SpecialEvent> = data.value.events.filter { it.type in FamilyGraph.PERSON_TYPES && !it.archived && it.id !in except }

    fun linkCandidates(except: Set<Long>): List<LinkCandidate> = candidates(except).map { LinkCandidate(it.id, it.personName?.takeIf { n -> n.isNotBlank() } ?: it.title) }

    fun weddings(): List<SpecialEvent> = data.value.events.filter { it.type == EventType.ANNIVERSARY }

    /** Saves all [links] and then proposes what now follows from them. */
    fun addLinks(links: List<PersonLink>) {
        if (links.isEmpty()) return
        val d = data.value
        viewModelScope.launch {
            container.family.addAll(links)
            val events = d.events.filter { !it.archived }
            val before = FamilyGraph.build(events, d.links)
            val after = FamilyGraph.build(events, d.links + links.map { it.normalized() })
            _proposal.value = withContext(Dispatchers.Default) { LinkSuggester.newlyPossible(before, after, events, dismissedOf(d.settings)) }
        }
    }

    fun closeProposal() {
        _proposal.value = emptyList()
    }

    fun applySuggestions(chosen: List<LinkSuggestion>) {
        if (chosen.isEmpty()) return
        viewModelScope.launch { container.family.addAll(chosen.map { it.link }) }
    }

    fun dismissSuggestions(hidden: List<LinkSuggestion>) {
        if (hidden.isEmpty()) return
        viewModelScope.launch {
            container.settings.update { it.copy(dismissedLinkSuggestions = (dismissedOf(it) + hidden.map { h -> h.key }).joinToString(",")) }
        }
    }

    private fun dismissedOf(settings: AppSettings): Set<String> = settings.dismissedLinkSuggestions.split(",").filter { it.isNotBlank() }.toSet()

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TiesViewModel(container) as T
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
