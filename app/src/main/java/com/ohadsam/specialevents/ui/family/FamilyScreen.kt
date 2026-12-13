package com.ohadsam.specialevents.ui.family

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.contacts.PhotoStore
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.family.BranchColors
import com.ohadsam.specialevents.domain.family.EdgeKind
import com.ohadsam.specialevents.domain.family.LinkCandidate
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.LinkText
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.family.TreePerson
import com.ohadsam.specialevents.domain.family.TreeScope
import com.ohadsam.specialevents.ui.common.AppIcons
import com.ohadsam.specialevents.ui.common.Illustration
import com.ohadsam.specialevents.ui.theme.SpecialAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val MIN_ZOOM = 0.25f
private const val MAX_ZOOM = 3f
private const val FIT_MAX = 1.1f
private const val MIN_READABLE = 0.8f
private const val NAME_UNITS = 14.5f
private const val LINE_UNITS = 11.5f
private const val PAD_UNITS = 8f
private const val PHOTO_R = 15f
private const val PHOTO_PX = 96

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(viewModel: FamilyViewModel, onBack: () -> Unit, onOpenEvent: (Long) -> Unit, onPrint: () -> Unit, startAdding: Boolean = false) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var searching by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    var adding by remember { mutableStateOf<SpecialEvent?>(null) }
    var showSuggestions by rememberSaveable { mutableStateOf(false) }
    var autoOpened by rememberSaveable { mutableStateOf(false) }
    val proposal by viewModel.proposal.collectAsStateWithLifecycle()
    // Opened from a person's card with "add a family tie": the dialog for that person appears at once.
    androidx.compose.runtime.LaunchedEffect(state.loading, startAdding) {
        if (startAdding && !autoOpened && !state.loading) {
            autoOpened = true
            adding = state.events.firstOrNull { it.id == viewModel.initialFocus }
        }
    }
    val imported by viewModel.imported.collectAsStateWithLifecycle()
    val openGedcom = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri -> uri?.let(viewModel::importGedcom) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.family_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = stringResource(R.string.action_back)) } },
                actions = {
                    IconButton(onClick = {
                        searching = !searching
                        if (!searching) viewModel.setQuery("")
                    }) { Icon(AppIcons.Search, contentDescription = stringResource(R.string.search_open)) }
                    IconButton(onClick = { showSuggestions = true }) {
                        androidx.compose.material3.BadgedBox(
                            badge = { if (state.suggestions.isNotEmpty()) androidx.compose.material3.Badge { Text(state.suggestions.size.toString()) } },
                        ) { Icon(AppIcons.MilestoneStar, contentDescription = stringResource(R.string.family_suggest_open)) }
                    }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(AppIcons.More, contentDescription = stringResource(R.string.action_more)) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.family_print)) }, onClick = { menu = false; onPrint() })
                            DropdownMenuItem(text = { Text(stringResource(R.string.family_export_svg)) }, onClick = { menu = false; FamilyExport.shareSvg(context, state) })
                            DropdownMenuItem(text = { Text(stringResource(R.string.family_export_pdf)) }, onClick = { menu = false; FamilyExport.sharePdf(context, state) })
                            DropdownMenuItem(text = { Text(stringResource(R.string.family_export_gedcom)) }, onClick = { menu = false; FamilyExport.shareGedcom(context, state) })
                            DropdownMenuItem(text = { Text(stringResource(R.string.family_import_gedcom)) }, onClick = { menu = false; openGedcom.launch(arrayOf("*/*")) })
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (searching) {
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    label = { Text(stringResource(R.string.family_search_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions.Default,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                )
                if (state.query.isNotBlank()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.matches.mapNotNull { state.graph.people[it] }.forEach { p ->
                            FilterChip(selected = false, onClick = { selected = p.id; viewModel.focusOn(p.openEventId) }, label = { Text(p.name) })
                        }
                        if (state.matches.isEmpty()) Text(stringResource(R.string.family_search_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.graph.people.isEmpty() -> EmptyTree(state.unlinked, state.pendingEvent) { adding = it }
                else -> {
                    if (state.focus != null) ScopeChips(state.scope, viewModel::setScope)
                    TreeCanvas(state, selected, onSelect = { selected = it })
                }
            }
        }
    }
    imported?.let { outcome ->
        val r = outcome.result
        AlertDialog(
            onDismissRequest = viewModel::importShown,
            text = {
                Text(
                    if (r == null) stringResource(R.string.family_import_none) else stringResource(R.string.family_import_done, r.people, r.events, r.links) + if (r.skippedPeople > 0) "\n" + stringResource(R.string.family_import_skipped, r.skippedPeople) else "",
                )
            },
            confirmButton = { TextButton(onClick = viewModel::importShown) { Text(stringResource(R.string.action_ok)) } },
        )
    }
    selected?.let { id ->
        state.graph.people[id]?.let { person ->
            PersonSheet(
                person = person,
                state = state,
                onDismiss = { selected = null },
                onOpenEvent = { selected = null; onOpenEvent(person.openEventId) },
                onFocus = { viewModel.focusOn(person.openEventId); selected = null },
                onAdd = { adding = state.events.firstOrNull { it.id == person.openEventId } },
                onRemove = viewModel::removeLink,
            )
        }
    }
    if (showSuggestions) {
        LinkSuggestionsSheet(
            titleRes = R.string.family_sug_title,
            suggestions = state.suggestions,
            onApply = viewModel::applySuggestions,
            onHide = viewModel::dismissSuggestions,
            onDismiss = { showSuggestions = false },
        )
    }
    if (proposal.isNotEmpty()) {
        LinkSuggestionsSheet(
            titleRes = R.string.family_sug_after_title,
            suggestions = proposal,
            onApply = viewModel::applySuggestions,
            onHide = viewModel::dismissSuggestions,
            onDismiss = viewModel::closeProposal,
        )
    }
    adding?.let { person ->
        AddLinkDialog(
            person = person,
            linkCandidates = viewModel.linkCandidates(setOf(person.id) + (state.graph.personOfEvent(person.id)?.eventIds.orEmpty())),
            candidates = viewModel.candidates(setOf(person.id) + (state.graph.personOfEvent(person.id)?.eventIds.orEmpty())),
            weddings = viewModel.weddings(),
            onDismiss = { adding = null },
            onSave = { link ->
                viewModel.addLink(link)
                viewModel.focusOn(person.id)
                adding = null
            },
        )
    }
}

@Composable
private fun ScopeChips(scope: TreeScope, onSelect: (TreeScope) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(TreeScope.ALL to R.string.family_scope_all, TreeScope.ANCESTORS to R.string.family_scope_ancestors, TreeScope.DESCENDANTS to R.string.family_scope_descendants).forEach { (s, label) ->
            FilterChip(selected = scope == s, onClick = { onSelect(s) }, label = { Text(stringResource(label)) })
        }
    }
}

@Composable
private fun EmptyTree(unlinked: List<SpecialEvent>, pending: SpecialEvent?, onPick: (SpecialEvent) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Illustration(R.drawable.il_onboarding_4, 160.dp)
                Text(stringResource(R.string.family_empty_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.family_empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                pending?.let { Button(onClick = { onPick(it) }) { Text(stringResource(R.string.family_start_with, it.personName ?: it.title)) } }
            }
        }
        if (unlinked.isNotEmpty()) {
            item { Text(stringResource(R.string.family_unlinked_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp)) }
            items(unlinked, key = { it.id }) { e ->
                Text(
                    com.ohadsam.specialevents.domain.stickers.Stickers.iconText(e.iconKey, "") + " " + (e.personName ?: e.title),
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(e) }.padding(vertical = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun TreeCanvas(state: FamilyState, selected: Long?, onSelect: (Long) -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val layout = remember(state.layout, rtl) { if (rtl) state.layout.mirrored() else state.layout }
    val density = LocalDensity.current.density
    var zoom by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var view by remember { mutableStateOf(IntSize.Zero) }
    // Fit the whole tree when it changes; when someone is in focus, centre on them instead.
    LaunchedEffect(layout, view, state.focus) {
        if (view.width == 0 || layout.width == 0f) return@LaunchedEffect
        val fit = minOf(view.width / (layout.width * density), view.height / (layout.height * density), FIT_MAX).coerceAtLeast(MIN_ZOOM)
        val focusNode = state.focus?.let { layout.nodeOf(it) }
        if (focusNode == null) {
            // Never smaller than readable: a wide tree starts centred and the rest is a pan away.
            zoom = maxOf(fit, MIN_READABLE)
            offset = Offset((view.width - layout.width * density * zoom) / 2f, maxOf(0f, (view.height - layout.height * density * zoom) / 2f))
        } else {
            zoom = maxOf(fit, 0.9f).coerceAtMost(FIT_MAX)
            offset = Offset(view.width / 2f - (focusNode.x + layout.nodeWidth / 2f) * density * zoom, view.height / 2f - (focusNode.y + layout.nodeHeight / 2f) * density * zoom)
        }
    }
    val measurer = rememberTextMeasurer()
    val ctx = LocalContext.current
    // The words of every box are built once per tree, not on every frame of a pan or zoom.
    val texts = remember(layout, state.today, state.settings.calendarMode) { layout.nodes.associate { it.person.id to FamilyText.lines(ctx, it.person, state.today, state.settings.calendarMode) } }
    val surface = MaterialTheme.colorScheme.surface
    val tonal = MaterialTheme.colorScheme.surfaceVariant
    val primary = MaterialTheme.colorScheme.primary
    val line = MaterialTheme.colorScheme.outline
    val ink = MaterialTheme.colorScheme.onSurface
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    val heart = MaterialTheme.colorScheme.tertiary
    // A colour per family branch (the same ones the printed tree uses) and the small round photos, loaded off the main thread.
    val branch = remember(state.graph) { BranchColors.assign(state.graph).mapValues { (_, hex) -> Color(android.graphics.Color.parseColor(hex)) } }
    val photos by produceState(emptyMap<Long, ImageBitmap>(), state.graph, state.events) {
        value = withContext(Dispatchers.IO) {
            val byId = state.events.associateBy { it.id }
            state.graph.people.values.mapNotNull { p ->
                p.eventIds.firstNotNullOfOrNull { byId[it]?.photoUri }?.let { PhotoStore.thumb(it, PHOTO_PX) }?.let { p.id to it.asImageBitmap() }
            }.toMap()
        }
    }
    Canvas(
        Modifier.fillMaxSize().clipToBounds().onSizeChanged { view = it }
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    val z = (zoom * gestureZoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                    offset = (offset - centroid) * (z / zoom) + centroid + pan
                    zoom = z
                }
            }
            .pointerInput(layout) {
                detectTapGestures { tap ->
                    val ux = (tap.x - offset.x) / (zoom * density)
                    val uy = (tap.y - offset.y) / (zoom * density)
                    layout.nodeAt(ux, uy)?.let { onSelect(it.person.id) }
                }
            },
    ) {
        withTransform({
            translate(offset.x, offset.y)
            scale(zoom * density, zoom * density, pivot = Offset.Zero)
        }) {
            layout.edges.forEach { e ->
                val path = Path().apply {
                    e.points.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }
                }
                drawPath(path, if (e.kind == EdgeKind.SPOUSE) heart else line, style = Stroke(width = if (e.kind == EdgeKind.SPOUSE) 2.4f else 1.6f))
            }
            layout.nodes.forEach { n ->
                val p = n.person
                val dead = p.death != null
                val isFocus = p.id == state.focus
                val matched = p.id in state.matches
                val topLeft = Offset(n.x, n.y)
                val size = Size(layout.nodeWidth, layout.nodeHeight)
                drawRoundRect(if (dead) tonal else surface, topLeft, size, CornerRadius(12f))
                drawRoundRect(
                    if (matched) SpecialAmber else branch[p.id] ?: primary,
                    topLeft,
                    size,
                    CornerRadius(12f),
                    style = Stroke(width = if (matched || isFocus || p.id == selected) 4f else 1.6f),
                )
                if (dead) {
                    // A small memorial candle in the corner (the printed tree draws the same one).
                    drawRoundRect(soft, Offset(n.x + layout.nodeWidth - 14f, n.y + 11f), Size(5f, 9f), CornerRadius(1f))
                    drawOval(SpecialAmber, Offset(n.x + layout.nodeWidth - 13.3f, n.y + 6f), Size(3.6f, 6f))
                }
                photos[p.id]?.let { bmp ->
                    val r = PHOTO_R
                    val circle = Path().apply { addOval(androidx.compose.ui.geometry.Rect(n.x - r / 2f, n.y - r / 2f, n.x + 3f * r / 2f, n.y + 3f * r / 2f)) }
                    clipPath(circle) {
                        drawImage(bmp, dstOffset = IntOffset((n.x - r / 2f).toInt(), (n.y - r / 2f).toInt()), dstSize = IntSize((2 * r).toInt(), (2 * r).toInt()))
                    }
                    drawCircle(branch[p.id] ?: primary, r, Offset(n.x + r / 2f, n.y + r / 2f), style = Stroke(width = 1.6f))
                }
                val maxW = ((layout.nodeWidth - 2 * PAD_UNITS)).toInt()
                val nameStyle = TextStyle(fontSize = (NAME_UNITS / density).sp, fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center)
                val nameText = measurer.measure(p.name, nameStyle, maxLines = 1, overflow = TextOverflow.Ellipsis, constraints = Constraints(maxWidth = maxW))
                drawText(nameText, topLeft = Offset(n.x + (layout.nodeWidth - nameText.size.width) / 2f, n.y + 10f))
                texts[p.id].orEmpty().take(3).forEachIndexed { i, text ->
                    val t = measurer.measure(text, TextStyle(fontSize = (LINE_UNITS / density).sp, color = soft, textAlign = TextAlign.Center), maxLines = 1, overflow = TextOverflow.Ellipsis, constraints = Constraints(maxWidth = maxW))
                    drawText(t, topLeft = Offset(n.x + (layout.nodeWidth - t.size.width) / 2f, n.y + 30f + i * 14f))
                }
            }
            layout.edges.filter { it.kind == EdgeKind.SPOUSE }.forEach { e ->
                val label = e.couple?.let(FamilyText::weddingShort) ?: return@forEach
                val mid = Offset((e.points.first().x + e.points.last().x) / 2f, e.points.first().y)
                val t = measurer.measure("♥ $label", TextStyle(fontSize = (9f / density).sp, color = heart), maxLines = 1)
                drawText(t, topLeft = Offset(mid.x - t.size.width / 2f, mid.y - 14f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonSheet(
    person: TreePerson,
    state: FamilyState,
    onDismiss: () -> Unit,
    onOpenEvent: () -> Unit,
    onFocus: () -> Unit,
    onAdd: () -> Unit,
    onRemove: (PersonLink) -> Unit,
) {
    val ctx = LocalContext.current
    val graph = state.graph
    val focusPerson = state.focus?.let { graph.people[it] }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(person.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (focusPerson != null && focusPerson.id != person.id) {
                Text(
                    stringResource(R.string.family_relation_to, focusPerson.name, FamilyText.relation(ctx, graph.relationOf(focusPerson.id, person.id), person.gender)),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            FamilyText.lines(ctx, person, state.today, state.settings.calendarMode, compact = false).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            graph.spousesOf[person.id].orEmpty().mapNotNull { sid -> graph.coupleOf(person.id, sid)?.let { c -> graph.people[sid] to c } }.forEach { (spouse, couple) ->
                Text(
                    listOfNotNull(FamilyText.relation(ctx, com.ohadsam.specialevents.domain.family.Relation.SPOUSE, spouse?.gender) + ": " + spouse?.name, FamilyText.weddingLong(ctx, couple, state.today, state.settings.calendarMode)).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenEvent) { Text(stringResource(R.string.family_open_event)) }
                OutlinedButton(onClick = onFocus) { Text(stringResource(R.string.family_focus_here)) }
                OutlinedButton(onClick = onAdd) { Text(stringResource(R.string.family_add_relation)) }
            }
            val mine = state.links.filter { l -> l.fromId in person.eventIds || l.toId in person.eventIds }
            if (mine.isNotEmpty()) {
                Text(stringResource(R.string.family_links_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
                mine.forEach { l ->
                    val otherId = if (l.fromId in person.eventIds) l.toId else l.fromId
                    val other = graph.personOfEvent(otherId)?.name ?: state.events.firstOrNull { it.id == otherId }?.title.orEmpty()
                    val text = when (l.kind) {
                        LinkKind.PARENT -> stringResource(if (l.fromId in person.eventIds) R.string.family_link_parent_of else R.string.family_link_child_of, other)
                        LinkKind.SPOUSE -> stringResource(R.string.family_link_spouse_of, other)
                        LinkKind.SAME -> stringResource(R.string.family_link_same_as, other)
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = { onRemove(l) }) { Text(stringResource(R.string.family_remove_link)) }
                    }
                }
            }
        }
    }
}

/** Picks how [person] is tied to someone else; saved as one [PersonLink]. */
@Composable
private fun AddLinkDialog(person: SpecialEvent, linkCandidates: List<LinkCandidate>, candidates: List<SpecialEvent>, weddings: List<SpecialEvent>, onDismiss: () -> Unit, onSave: (PersonLink) -> Unit) {
    var kind by rememberSaveable { mutableStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable { mutableStateOf<Long?>(null) }
    var wedding by rememberSaveable { mutableStateOf<Long?>(null) }
    val name = person.personName ?: person.title
    var sentence by rememberSaveable { mutableStateOf("") }
    val resolved = remember(sentence, linkCandidates) { LinkText.resolve(sentence, linkCandidates) }
    val completions = remember(sentence, linkCandidates) { LinkText.completions(sentence, linkCandidates).filter { it.trim() != sentence.trim() } }
    val shown = candidates.filter { query.isBlank() || (it.personName ?: it.title).contains(query.trim(), ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.family_link_title, name)) },
        text = {
            Column(Modifier.heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = sentence,
                    onValueChange = { sentence = it },
                    label = { Text(stringResource(R.string.family_text_label)) },
                    placeholder = { Text(stringResource(R.string.family_text_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (resolved != null) {
                    Text(
                        stringResource(R.string.family_text_understood, name, resolved.word, resolved.candidate.name),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else if (sentence.isNotBlank()) {
                    if (completions.isEmpty()) Text(stringResource(R.string.family_text_unclear), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    completions.forEach { c ->
                        Text(c, Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { sentence = c }.padding(vertical = 12.dp), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        completions.forEach { c -> FilterChip(selected = false, onClick = { sentence = c }, label = { Text(c.trim()) }) }
                    }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(R.string.family_kind_parent, R.string.family_kind_child, R.string.family_kind_spouse, R.string.family_kind_same).forEachIndexed { i, label ->
                        FilterChip(selected = kind == i, onClick = { kind = i }, label = { Text(stringResource(label)) })
                    }
                }
                OutlinedTextField(query, { query = it }, label = { Text(stringResource(R.string.family_pick_person)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (candidates.isEmpty()) Text(stringResource(R.string.family_no_candidates), style = MaterialTheme.typography.bodyMedium)
                LazyColumn(Modifier.heightIn(max = 220.dp)) {
                    items(shown, key = { it.id }) { e ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { chosen = e.id }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text((com.ohadsam.specialevents.domain.stickers.Stickers.iconText(e.iconKey, "") + " " + (e.personName ?: e.title)).trim(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (chosen == e.id) MaterialTheme.colorScheme.primary else Color.Unspecified, fontWeight = if (chosen == e.id) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
                if (kind == 2 && weddings.isNotEmpty()) {
                    Text(stringResource(R.string.family_pick_wedding), style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = wedding == null, onClick = { wedding = null }, label = { Text(stringResource(R.string.family_no_wedding)) })
                        weddings.forEach { w -> FilterChip(selected = wedding == w.id, onClick = { wedding = w.id }, label = { Text(w.title) }) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = chosen != null || resolved != null,
                onClick = {
                    resolved?.let { onSave(it.linkFor(person.id)); return@TextButton }
                    val other = chosen ?: return@TextButton
                    onSave(
                        when (kind) {
                            0 -> PersonLink(person.id, other, LinkKind.PARENT)
                            1 -> PersonLink(other, person.id, LinkKind.PARENT)
                            2 -> PersonLink(person.id, other, LinkKind.SPOUSE, wedding)
                            else -> PersonLink(person.id, other, LinkKind.SAME)
                        },
                    )
                },
            ) { Text(stringResource(R.string.family_save_link)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
