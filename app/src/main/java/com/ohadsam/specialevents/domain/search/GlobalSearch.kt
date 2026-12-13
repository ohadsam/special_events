package com.ohadsam.specialevents.domain.search

import com.ohadsam.specialevents.domain.TextSearch

enum class GlobalKind { SETTING, GUIDE, TEMPLATE }

/**
 * Something the general search can lead to besides events: a setting or screen, a guide topic, a greeting template.
 * [haystack] is everything searchable (title, description, body); [target] says where to go (`section:backup`, `route:groups`, `guide:editor`).
 */
data class GlobalEntry(val kind: GlobalKind, val title: String, val subtitle: String?, val haystack: String, val target: String)

/** The general search over the app's own content. Pure: the entries are built where the strings are. */
object GlobalSearch {
    const val DEFAULT_LIMIT = 8
    private const val GUIDE_LIMIT = 4
    private const val TEMPLATE_LIMIT = 3
    private const val TITLE_SCORE = 2
    private const val BODY_SCORE = 1

    /**
     * Entries whose words all appear: those with the words in the title first, then the rest, each alphabetically. Each kind has its own
     * quota (settings first), so a word that fills the guide or the templates can no longer push the matching settings out of the list.
     */
    fun search(query: String, entries: List<GlobalEntry>, limit: Int = DEFAULT_LIMIT): List<GlobalEntry> {
        val words = TextSearch.normalize(query).split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val ranked = entries.mapNotNull { e ->
            val title = TextSearch.normalize(e.title)
            val all = TextSearch.normalize(e.title + " " + e.haystack)
            val score = when {
                words.all { it in title } -> TITLE_SCORE
                words.all { it in all } -> BODY_SCORE
                else -> 0
            }
            if (score == 0) null else score to e
        }.sortedWith(compareByDescending<Pair<Int, GlobalEntry>> { it.first }.thenBy { it.second.title }).map { it.second }
        fun of(kind: GlobalKind, max: Int) = ranked.filter { it.kind == kind }.take(max)
        return of(GlobalKind.SETTING, limit) + of(GlobalKind.GUIDE, GUIDE_LIMIT) + of(GlobalKind.TEMPLATE, TEMPLATE_LIMIT)
    }
}
