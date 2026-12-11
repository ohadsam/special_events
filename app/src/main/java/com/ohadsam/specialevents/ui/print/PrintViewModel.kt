package com.ohadsam.specialevents.ui.print

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ohadsam.specialevents.AppContainer
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.backup.BackupFiles
import com.ohadsam.specialevents.calendar.HebrewCalendar
import com.ohadsam.specialevents.calendar.HebrewNumerals
import com.ohadsam.specialevents.calendar.Parsha
import com.ohadsam.specialevents.calendar.ParshaNames
import com.ohadsam.specialevents.calendar.CityTimes
import com.ohadsam.specialevents.data.prefs.AppSettings
import com.ohadsam.specialevents.data.prefs.CalendarMode
import com.ohadsam.specialevents.domain.CalendarData
import com.ohadsam.specialevents.domain.CalendarLevel
import com.ohadsam.specialevents.domain.EventTimeline
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.UpcomingItem
import com.ohadsam.specialevents.domain.family.BranchColors
import com.ohadsam.specialevents.domain.family.FamilyGraph
import com.ohadsam.specialevents.domain.family.FamilyLayout
import com.ohadsam.specialevents.domain.family.FamilyTreeSvg
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.greetings.GreetingCatalog
import com.ohadsam.specialevents.domain.greetings.GreetingRenderer
import com.ohadsam.specialevents.domain.greetings.GreetingTemplate
import com.ohadsam.specialevents.domain.groups.EventGroup
import com.ohadsam.specialevents.domain.print.CardPage
import com.ohadsam.specialevents.domain.print.YearbookPerson
import com.ohadsam.specialevents.domain.print.CardTheme
import com.ohadsam.specialevents.domain.print.ListSheet
import com.ohadsam.specialevents.domain.print.MonthLabels
import com.ohadsam.specialevents.domain.print.MonthSheet
import com.ohadsam.specialevents.domain.print.MonthSheetBuilder
import com.ohadsam.specialevents.domain.print.Paper
import com.ohadsam.specialevents.domain.print.TimesLabels
import com.ohadsam.specialevents.domain.print.TimesLines
import com.ohadsam.specialevents.domain.print.YearLabels
import com.ohadsam.specialevents.domain.print.YearSheetBuilder
import com.ohadsam.specialevents.domain.print.PrintFont
import com.ohadsam.specialevents.domain.print.PrintHtml
import com.ohadsam.specialevents.domain.print.PrintRow
import com.ohadsam.specialevents.domain.print.PrintSection
import com.ohadsam.specialevents.domain.print.PrintStyle
import com.ohadsam.specialevents.domain.views.GroupBy
import com.ohadsam.specialevents.domain.views.SortBy
import com.ohadsam.specialevents.domain.views.ViewEngine
import com.ohadsam.specialevents.domain.views.ViewFilter
import com.ohadsam.specialevents.domain.views.ViewSpec
import com.ohadsam.specialevents.greetings.GreetingContexts
import com.ohadsam.specialevents.location.Places
import com.ohadsam.specialevents.print.PrintOutput
import com.ohadsam.specialevents.ui.calendar.markText
import com.ohadsam.specialevents.ui.common.defaultEmoji
import com.ohadsam.specialevents.ui.common.gregorianLong
import com.ohadsam.specialevents.ui.common.gregorianMonthYear
import com.ohadsam.specialevents.ui.common.gregorianShort
import com.ohadsam.specialevents.ui.common.hebrewMonthYear
import com.ohadsam.specialevents.ui.common.labelRes
import com.ohadsam.specialevents.ui.family.FamilyText
import com.ohadsam.specialevents.ui.upcoming.groupTitleText
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PrintKind { CARD, MONTH, YEAR, BOOK, TREE, LIST, FAMILY_BOOK, WEEK }

data class PrintState(
    val loading: Boolean = true,
    val kind: PrintKind = PrintKind.CARD,
    val style: PrintStyle = PrintStyle(),
    val events: List<SpecialEvent> = emptyList(),
    val groups: List<EventGroup> = emptyList(),
    val allTags: List<String> = emptyList(),
    // greeting card
    val cardEventId: Long? = null,
    val templates: List<GreetingTemplate> = emptyList(),
    val templateId: Long? = null,
    val headline: String = "",
    val theme: CardTheme = CardTheme.CLASSIC,
    val includePhoto: Boolean = true,
    val includeDates: Boolean = true,
    // family tree
    val branchColors: Boolean = true,
    // month sheet
    val month: LocalDate = LocalDate.now().withDayOfMonth(1),
    /** Any day of the week to print on the week sheet. */
    val weekAnchor: LocalDate = LocalDate.now(),
    val showMarks: Boolean = true,
    // list
    val year: Int = LocalDate.now().year,
    val filter: ViewFilter = ViewFilter(),
    val groupBy: GroupBy = GroupBy.MONTH,
    val html: String = "",
    val jobName: String = "",
    val busy: Boolean = false,
    val message: Int? = null,
)

/** Builds the page for the chosen printout (card, month sheet or list) whenever an option changes. */
class PrintViewModel(private val container: AppContainer, private val initialEventId: Long?, private val startOnTree: Boolean = false) : ViewModel() {
    private val _state = MutableStateFlow(PrintState())
    val state: StateFlow<PrintState> = _state.asStateFlow()
    private val context get() = container.appContext
    private var settings = AppSettings()
    private var membership: Map<Long, Set<Long>> = emptyMap()
    private var familyLinks: List<PersonLink> = emptyList()

    init {
        viewModelScope.launch {
            settings = container.settings.settings.first()
            membership = container.groups.membership.first()
            familyLinks = container.family.snapshot()
            val events = container.events.allEvents.first().filter { !it.archived }
            val groups = container.groups.groups.first()
            val templates = GreetingCatalog.BUILT_IN + container.greetings.customTemplates.first()
            val chosen = initialEventId?.takeIf { id -> events.any { it.id == id } } ?: events.firstOrNull()?.id
            _state.update {
                it.copy(
                    loading = false,
                    kind = if (startOnTree) PrintKind.TREE else if (initialEventId != null) PrintKind.CARD else PrintKind.MONTH,
                    month = CalendarData.monthSpan(LocalDate.now(), settings.calendarMode == CalendarMode.HEBREW).first,
                    events = events,
                    groups = groups,
                    allTags = events.flatMap { e -> e.tags.map { t -> t.name } }.distinct().sorted(),
                    cardEventId = chosen,
                    templates = templates,
                    style = it.style.copy(paper = if (initialEventId != null && !startOnTree) Paper.A5 else Paper.A4, landscape = startOnTree),
                )
            }
            rebuild()
        }
    }

    fun setKind(kind: PrintKind) = change { it.copy(kind = kind, style = it.style.copy(paper = if (kind == PrintKind.CARD) Paper.A5 else Paper.A4, landscape = kind == PrintKind.TREE || kind == PrintKind.WEEK)) }

    fun setPaper(paper: Paper) = change { it.copy(style = it.style.copy(paper = paper)) }

    fun setFont(font: PrintFont) = change { it.copy(style = it.style.copy(font = font)) }

    fun setAccent(hex: String) = change { it.copy(style = it.style.copy(accent = hex)) }

    fun setCardEvent(id: Long) = change { it.copy(cardEventId = id, headline = "") }

    fun setTemplate(id: Long?) = change { it.copy(templateId = id) }

    fun setHeadline(text: String) = change { it.copy(headline = text) }

    fun setTheme(theme: CardTheme) = change { it.copy(theme = theme) }

    fun setIncludePhoto(on: Boolean) = change { it.copy(includePhoto = on) }

    fun setBranchColors(on: Boolean) = change { it.copy(branchColors = on) }

    fun setIncludeDates(on: Boolean) = change { it.copy(includeDates = on) }

    fun stepWeek(delta: Int) = change { it.copy(weekAnchor = it.weekAnchor.plusWeeks(delta.toLong())) }

    fun stepMonth(delta: Int) = change { it.copy(month = CalendarData.step(CalendarLevel.MONTH, it.month, delta, settings.calendarMode == CalendarMode.HEBREW)) }

    fun setShowMarks(on: Boolean) = change { it.copy(showMarks = on) }

    fun stepYear(delta: Int) = change { it.copy(year = it.year + delta) }

    fun toggleType(type: EventType) = change { s -> s.copy(filter = s.filter.copy(types = if (type in s.filter.types) s.filter.types - type else s.filter.types + type)) }

    fun toggleGroup(id: Long) = change { s -> s.copy(filter = s.filter.copy(groups = if (id in s.filter.groups) s.filter.groups - id else s.filter.groups + id)) }

    fun toggleTag(tag: String) = change { s -> s.copy(filter = s.filter.copy(tags = if (tag in s.filter.tags) s.filter.tags - tag else s.filter.tags + tag)) }

    fun setGroupBy(by: GroupBy) = change { it.copy(groupBy = by) }

    fun messageShown() = _state.update { it.copy(message = null) }

    /** Writes the page as a picture into the cache and hands it over; reports in [message] when the device could not draw it. */
    fun shareImage(onReady: (java.io.File) -> Unit) {
        _state.update { it.copy(busy = true) }
        PrintOutput.renderToPng(context, _state.value.html, java.io.File(context.cacheDir, "share")) { file ->
            _state.update { it.copy(busy = false, message = if (file == null) R.string.print_image_failed else null) }
            file?.let(onReady)
        }
    }

    /** Saves the current page as an .html file (all styles inline, photos embedded) and hands it over for sharing or saving. */
    fun exportHtml(onReady: (java.io.File) -> Unit) {
        val html = _state.value.html
        viewModelScope.launch {
            val file = withContext(Dispatchers.IO) {
                BackupFiles.backupFile(context, BackupFiles.fileName("presentsimple-print", "html", LocalDate.now())).also { it.writeText(html, Charsets.UTF_8) }
            }
            onReady(file)
        }
    }

    private fun change(transform: (PrintState) -> PrintState) {
        _state.update(transform)
        rebuild()
    }

    private var building: Job? = null

    private fun rebuild() {
        val s = _state.value
        if (s.loading) return
        // A newer option change replaces the build in flight, so a slow old page can never overwrite a newer one.
        building?.cancel()
        building = viewModelScope.launch {
            val (html, job) = withContext(Dispatchers.Default) {
                when (s.kind) {
                    PrintKind.CARD -> cardHtml(s)
                    PrintKind.MONTH -> monthHtml(s)
                    PrintKind.YEAR -> yearHtml(s)
                    PrintKind.BOOK -> bookHtml(s)
                    PrintKind.TREE -> treeHtml(s)
                    PrintKind.LIST -> listHtml(s)
                    PrintKind.FAMILY_BOOK -> familyBookHtml(s)
                    PrintKind.WEEK -> weekHtml(s)
                }
            }
            _state.update { it.copy(html = html, jobName = job) }
        }
    }

    private fun cardHtml(s: PrintState): Pair<String, String> {
        val event = s.events.firstOrNull { it.id == s.cardEventId } ?: return PrintHtml.card(CardPage("🎉", context.getString(R.string.print_card_empty), ""), s.style) to context.getString(R.string.print_card_empty)
        val today = LocalDate.now()
        val item = EventTimeline.forEvent(event, today, 1, settings.dateRules).firstOrNull()
        val template = s.templates.firstOrNull { it.id == s.templateId } ?: GreetingCatalog.forEvent(event.type, event.gender, item?.milestone, emptyList()).firstOrNull()
        val message = if (template != null && item != null) GreetingRenderer.render(template.body, GreetingContexts.of(event, item)) else ""
        val name = event.personName ?: event.title
        val headline = s.headline.ifBlank { context.getString(R.string.print_card_headline, name) }
        val footer = if (s.includeDates && item != null) "${gregorianLong(item.date)} · ${item.hebrew.format()}" else null
        val accent = event.colorArgb?.let { "#%06X".format(it and 0xFFFFFF) } ?: s.style.accent
        val page = CardPage(
            emoji = event.iconKey ?: event.type.defaultEmoji(),
            headline = headline,
            message = message,
            footer = footer,
            photoDataUri = if (s.includePhoto) PrintOutput.photoDataUri(event.photoUri) else null,
            theme = s.theme,
        )
        return PrintHtml.card(page, s.style.copy(accent = accent)) to headline
    }

    /** Small photos for the tree boxes, by person id; people without a photo are simply left out. */
    private fun treePhotos(graph: FamilyGraph, events: List<SpecialEvent>): Map<Long, String> {
        val byId = events.associateBy { it.id }
        return graph.people.values.mapNotNull { p ->
            p.eventIds.firstNotNullOfOrNull { byId[it]?.photoUri }?.let { PrintOutput.photoDataUri(it, TREE_PHOTO_PX) }?.let { p.id to it }
        }.toMap()
    }

    /** A printable family yearbook: the tree on the cover, then every person with photo, facts and tracked dates. */
    private fun familyBookHtml(s: PrintState): Pair<String, String> {
        val title = context.getString(R.string.family_book_title)
        val today = LocalDate.now()
        val graph = FamilyGraph.build(s.events, familyLinks)
        val byId = s.events.associateBy { it.id }
        val rtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        val svg = if (graph.people.isEmpty()) "" else FamilyTreeSvg.build(
            FamilyLayout.compute(graph),
            lines = { FamilyText.lines(context, it, today, settings.calendarMode) },
            wedding = FamilyText::weddingShort,
            accent = s.style.accent,
            rtl = rtl,
            title = null,
            branchColors = if (s.branchColors) BranchColors.assign(graph) else emptyMap(),
            photos = if (s.includePhoto) treePhotos(graph, s.events) else emptyMap(),
        )
        val people = graph.people.values.sortedBy { it.name }.map { p ->
            val own = p.eventIds.mapNotNull { byId[it] }
            val dates = own.mapNotNull { e ->
                EventTimeline.forEvent(e, today, 1, settings.dateRules).firstOrNull()?.let { "${e.iconKey ?: e.type.defaultEmoji()} ${e.title} · ${gregorianLong(it.date)} · ${it.hebrew.format()}" }
            }
            YearbookPerson(p.name, own.firstNotNullOfOrNull { it.photoUri }?.let { PrintOutput.photoDataUri(it) }, FamilyText.lines(context, p, today, settings.calendarMode, compact = false), dates)
        }
        return PrintHtml.yearbook(title, svg, people, context.getString(R.string.family_book_empty), s.style) to title
    }

    /** The whole family tree as one landscape page: the same SVG as the export, in the chosen accent colour. */
    private fun treeHtml(s: PrintState): Pair<String, String> {
        val title = context.getString(R.string.family_title)
        val graph = FamilyGraph.build(s.events, familyLinks)
        val layout = FamilyLayout.compute(graph)
        val rtl = context.resources.configuration.layoutDirection == android.view.View.LAYOUT_DIRECTION_RTL
        val svg = FamilyTreeSvg.build(
            layout,
            lines = { FamilyText.lines(context, it, LocalDate.now(), settings.calendarMode) },
            wedding = FamilyText::weddingShort,
            accent = s.style.accent,
            rtl = rtl,
            title = title,
            branchColors = if (s.branchColors) BranchColors.assign(graph) else emptyMap(),
            photos = if (s.includePhoto) treePhotos(graph, s.events) else emptyMap(),
        )
        return PrintHtml.tree(title, svg, s.style) to title
    }

    private fun monthSheet(events: List<SpecialEvent>, first: LocalDate, mode: CalendarMode, showMarks: Boolean, withTimes: Boolean): Pair<MonthSheet, String> {
        val gridFirst = CalendarData.monthGrid(first, mode == CalendarMode.HEBREW, settings.weekStartsOnSunday).let { it.first().first().date to it.last().last().date }
        val items = EventTimeline.between(
            events, gridFirst.first, gridFirst.second, LocalDate.now(), settings.inIsrael, settings.dateRules,
        ).groupBy { it.date }
        val labels = MonthLabels(
            weekdays = { sundayFirst -> weekdayLetters(sundayFirst) },
            mark = { markText(context, it) },
            entry = { item -> (item.event.iconKey ?: item.event.type.defaultEmoji()) + " " + item.event.title + (item.number?.let { " ($it)" } ?: "") },
            parsha = { date -> Parsha.ofShabbat(date, settings.inIsrael)?.let { context.getString(R.string.calendar_parsha, ParshaNames.label(it)) } },
        )
        val title = if (mode == CalendarMode.HEBREW) hebrewMonthYear(HebrewCalendar.fromLocalDate(first)) else gregorianMonthYear(first)
        val subtitle = if (mode == CalendarMode.DUAL) hebrewSpan(first) else null
        val sheet = MonthSheetBuilder.build(first, mode, settings.weekStartsOnSunday, settings.inIsrael, items, labels, title, subtitle, showMarks)
        return (if (withTimes) sheet.copy(footer = TimesLines.build(first, settings.inIsrael, timesLabels())) else sheet) to title
    }

    /** The clock of the chosen place, used for candle lighting and nightfall in the year book. */
    private fun timesLabels(): TimesLabels {
        // The cities chosen in settings, side by side; the main place when the list is empty.
        val places = settings.timesPlaceIds.mapNotNull(Places::byId).ifEmpty { listOf(Places.byId(settings.placeId) ?: Places.JERUSALEM) }
        val cities = CityTimes(places, settings.tzeit)
        return TimesLabels(
            date = { d -> gregorianShort(d) + " · " + HebrewCalendar.fromLocalDate(d).format(withYear = false) },
            mark = { markText(context, it) },
            parsha = { d -> Parsha.ofShabbat(d, settings.inIsrael)?.let { context.getString(R.string.calendar_parsha, ParshaNames.label(it)) } },
            candles = { d -> cities.candles(d) },
            nightfall = { d -> cities.nightfall(d) },
            shabbat = { parsha, candles, nightfall ->
                listOfNotNull(
                    parsha ?: context.getString(R.string.times_shabbat),
                    candles?.let { context.getString(R.string.times_candles, it) },
                    nightfall?.let { context.getString(R.string.times_nightfall, it) },
                ).joinToString("\n")
            },
            holyIn = { context.getString(R.string.times_holy_in, it) },
            holyOut = { context.getString(R.string.times_holy_out, it) },
            fastStart = { d -> cities.fastStart(d) },
            fastEnd = { d -> cities.fastEnd(d) },
            fastLine = { start, end ->
                listOf(start?.let { context.getString(R.string.times_fast_from, it) } ?: context.getString(R.string.times_fast_tisha_note), context.getString(R.string.times_fast_to, end)).joinToString("\n")
            },
        )
    }

    /** One week on a landscape page: seven tall day boxes with their events and marks, and the times of that week under them. */
    private fun weekHtml(s: PrintState): Pair<String, String> {
        // The week is found in a civil-month grid; a Hebrew-only calendar setting shows both dates on the sheet.
        val mode = if (settings.calendarMode == CalendarMode.HEBREW) CalendarMode.DUAL else settings.calendarMode
        val first = s.weekAnchor.withDayOfMonth(1)
        val (sheet, _) = monthSheet(s.events, first, mode, s.showMarks, withTimes = false)
        val week = sheet.weeks.firstOrNull { w -> w.any { it.date == s.weekAnchor } } ?: sheet.weeks.first()
        val range = week.first().date..week.last().date
        val labels = timesLabels()
        val times = (setOf(range.start.withDayOfMonth(1), range.endInclusive.withDayOfMonth(1))).flatMap { m -> TimesLines.build(m, settings.inIsrael, labels, only = range) }
        val title = context.getString(R.string.print_week_title, gregorianShort(range.start))
        return PrintHtml.week(sheet.copy(title = title, subtitle = null, weeks = listOf(week), footer = times), s.style) to title
    }

    private fun monthHtml(s: PrintState): Pair<String, String> {
        val (sheet, title) = monthSheet(s.events, s.month, settings.calendarMode, s.showMarks, withTimes = false)
        return PrintHtml.month(sheet, s.style) to title
    }

    /** The designed year: twelve month pages, each with its grid, marks, and a list of Shabbat / holiday / fast times under it. */
    private fun bookHtml(s: PrintState): Pair<String, String> {
        val mode = if (settings.calendarMode == CalendarMode.HEBREW) CalendarMode.DUAL else settings.calendarMode
        val sheets = (1..MONTHS_IN_YEAR).map { month -> monthSheet(s.events, LocalDate.of(s.year, month, 1), mode, showMarks = true, withTimes = true).first }
        val title = context.getString(R.string.print_year_title, s.year)
        return PrintHtml.book(title, sheets, s.style) to title
    }

    private fun yearHtml(s: PrintState): Pair<String, String> {
        val items = EventTimeline.between(s.events, LocalDate.of(s.year, 1, 1), LocalDate.of(s.year, 12, 31), LocalDate.now(), settings.inIsrael, settings.dateRules).groupBy { it.date }
        val labels = YearLabels(
            monthTitle = { month -> java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault()) },
            weekdays = { sundayFirst -> weekdayLetters(sundayFirst) },
            entry = { item -> (item.event.iconKey ?: item.event.type.defaultEmoji()) + " " + item.event.title },
        )
        val title = context.getString(R.string.print_year_title, s.year)
        val subtitle = if (settings.calendarMode == CalendarMode.GREGORIAN) null else HebrewCalendar.yearLabel(HebrewCalendar.fromLocalDate(LocalDate.of(s.year, 7, 1)).year)
        val sheet = YearSheetBuilder.build(s.year, settings.weekStartsOnSunday, settings.inIsrael, items, labels, title, subtitle, s.showMarks)
        return PrintHtml.year(sheet, s.style) to title
    }

    private fun hebrewSpan(first: LocalDate): String {
        val a = hebrewMonthYear(HebrewCalendar.fromLocalDate(first))
        val b = hebrewMonthYear(HebrewCalendar.fromLocalDate(first.withDayOfMonth(first.lengthOfMonth())))
        return if (a == b) a else "$a – $b"
    }

    private fun weekdayLetters(sundayFirst: Boolean): List<String> {
        val letters = (1..DAYS_IN_WEEK).map { HebrewNumerals.toHebrew(it) }
        return if (sundayFirst) letters else letters.drop(1) + letters.first()
    }

    private fun listHtml(s: PrintState): Pair<String, String> {
        val from = LocalDate.of(s.year, 1, 1)
        val to = LocalDate.of(s.year, 12, 31)
        val items = EventTimeline.between(s.events, from, to, LocalDate.now(), settings.inIsrael, settings.dateRules)
        val spec = ViewSpec(s.filter, s.groupBy, SortBy.DATE, true)
        val names = s.groups.associate { it.id to listOfNotNull(it.emoji, it.name).joinToString(" ") }
        val sections = ViewEngine.apply(items, spec, settings.weekStartsOnSunday, membership, s.groups.map { it.id }).map { g ->
            PrintSection(groupTitleText(context, g.key, names).takeIf { s.groupBy != GroupBy.NONE }, g.items.map(::rowOf))
        }
        val title = context.getString(R.string.print_list_title, s.year)
        val sheet = ListSheet(
            title,
            context.getString(R.string.print_list_count, sections.sumOf { it.rows.size }),
            sections,
            listOf(R.string.print_col_date, R.string.print_col_name, R.string.print_col_kind, R.string.print_col_detail).map(context::getString),
        )
        return PrintHtml.list(sheet, s.style) to title
    }

    private fun rowOf(item: UpcomingItem): PrintRow {
        val detail = item.number?.let { if (item.event.type == EventType.BIRTHDAY) context.getString(R.string.share_card_age, it) else context.getString(R.string.share_card_years, it) }.orEmpty()
        return PrintRow(gregorianShort(item.date) + " · " + item.hebrew.format(withYear = false), item.event.title, context.getString(item.event.type.labelRes()), detail)
    }

    class Factory(private val container: AppContainer, private val eventId: Long?, private val startOnTree: Boolean = false) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PrintViewModel(container, eventId, startOnTree) as T
    }

    private companion object {
        const val MONTHS_IN_YEAR = 12
        const val TREE_PHOTO_PX = 96
        const val DAYS_IN_WEEK = 7
    }
}
