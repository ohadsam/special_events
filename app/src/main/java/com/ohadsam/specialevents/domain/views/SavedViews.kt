package com.ohadsam.specialevents.domain.views

import com.ohadsam.specialevents.domain.EventType
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

/** A named arrangement of the upcoming list: grouping, order, display and the filters that are not tied to a date or a search text. */
data class SavedView(
    val name: String,
    val groupBy: GroupBy,
    val sortBy: SortBy,
    val ascending: Boolean,
    val display: DisplayMode,
    val collapsed: Boolean,
    val types: Set<EventType> = emptySet(),
    val tags: Set<String> = emptySet(),
    val groups: Set<Long> = emptySet(),
    val milestonesOnly: Boolean = false,
) {
    val filter: ViewFilter get() = ViewFilter(types = types, tags = tags, groups = groups, milestonesOnly = milestonesOnly)
}

/** Reads and writes the list of saved views kept as one JSON text in the settings. Unreadable entries are dropped, never fatal. */
object SavedViews {
    const val MAX_VIEWS = 20
    const val MAX_NAME = 40

    fun encode(views: List<SavedView>): String = JsonArray(
        views.map { v ->
            buildJsonObject {
                put("name", v.name)
                put("groupBy", v.groupBy.name)
                put("sortBy", v.sortBy.name)
                put("ascending", v.ascending)
                put("display", v.display.name)
                put("collapsed", v.collapsed)
                put("types", JsonArray(v.types.map { JsonPrimitive(it.name) }))
                put("tags", JsonArray(v.tags.map { JsonPrimitive(it) }))
                put("groups", JsonArray(v.groups.map { JsonPrimitive(it) }))
                put("milestones", v.milestonesOnly)
            }
        },
    ).toString()

    fun decode(text: String): List<SavedView> {
        if (text.isBlank()) return emptyList()
        val array = runCatching { Json.parseToJsonElement(text).jsonArray }.getOrNull() ?: return emptyList()
        return array.mapNotNull { runCatching { parse(it.jsonObject) }.getOrNull() }.take(MAX_VIEWS)
    }

    /** Adds [view], or replaces the one with the same name (ignoring case); the newest comes last. */
    fun upsert(views: List<SavedView>, view: SavedView): List<SavedView> {
        val name = view.name.trim().take(MAX_NAME)
        if (name.isEmpty()) return views
        val kept = views.filterNot { it.name.equals(name, ignoreCase = true) }
        return (kept + view.copy(name = name)).takeLast(MAX_VIEWS)
    }

    fun remove(views: List<SavedView>, name: String): List<SavedView> = views.filterNot { it.name.equals(name, ignoreCase = true) }

    private fun parse(o: JsonObject): SavedView? {
        fun str(key: String) = (o[key] as? JsonPrimitive)?.contentOrNull
        fun strings(key: String): List<String> = (o[key] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        val name = str("name")?.trim()?.take(MAX_NAME)?.takeIf { it.isNotEmpty() } ?: return null
        return SavedView(
            name = name,
            groupBy = GroupBy.entries.firstOrNull { it.name == str("groupBy") } ?: GroupBy.PROXIMITY,
            sortBy = SortBy.entries.firstOrNull { it.name == str("sortBy") } ?: SortBy.DATE,
            ascending = (o["ascending"] as? JsonPrimitive)?.booleanOrNull ?: true,
            display = DisplayMode.entries.firstOrNull { it.name == str("display") } ?: DisplayMode.CARDS,
            collapsed = (o["collapsed"] as? JsonPrimitive)?.booleanOrNull ?: false,
            types = strings("types").mapNotNull { n -> EventType.entries.firstOrNull { it.name == n } }.toSet(),
            tags = strings("tags").toSet(),
            groups = (o["groups"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.longOrNull }.toSet(),
            milestonesOnly = (o["milestones"] as? JsonPrimitive)?.booleanOrNull ?: false,
        )
    }
}
