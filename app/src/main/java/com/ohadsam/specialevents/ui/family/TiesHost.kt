package com.ohadsam.specialevents.ui.family

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.family.LinkCandidate
import com.ohadsam.specialevents.domain.family.LinkKind
import com.ohadsam.specialevents.domain.family.MultiLinkText
import com.ohadsam.specialevents.domain.family.PersonLink
import com.ohadsam.specialevents.domain.stickers.Stickers

/**
 * The "add family ties" flow for [person], the same on every screen that offers it: the sheet to write or tick the ties, and afterwards
 * the suggestions that follow from them. Nothing is shown while [person] is null.
 */
@Composable
fun TiesHost(vm: TiesViewModel, person: SpecialEvent?, onClose: () -> Unit, onSaved: (SpecialEvent) -> Unit = {}) {
    val data by vm.data.collectAsStateWithLifecycle()
    val proposal by vm.proposal.collectAsStateWithLifecycle()
    if (person != null) {
        val same = remember(person.id, data) { vm.sameAs(person.id) }
        AddTiesSheet(
            person = person,
            linkCandidates = remember(data, same) { vm.linkCandidates(same) },
            candidates = remember(data, same) { vm.candidates(same) },
            weddings = remember(data) { vm.weddings() },
            onDismiss = onClose,
            onSave = { links ->
                vm.addLinks(links)
                onSaved(person)
                onClose()
            },
        )
    }
    if (proposal.isNotEmpty()) {
        LinkSuggestionsSheet(
            titleRes = R.string.family_sug_after_title,
            suggestions = proposal,
            onApply = vm::applySuggestions,
            onHide = vm::dismissSuggestions,
            onDismiss = vm::closeProposal,
        )
    }
}

private const val MAX_SHOWN = 60
private const val MAX_COMPLETIONS = 5
private val SEPARATORS = charArrayOf(',', '،', ';', '\n')

/** Written ties (several, comma separated, with autocomplete) and a ticked list; both end up as one batch of links. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddTiesSheet(
    person: SpecialEvent,
    linkCandidates: List<LinkCandidate>,
    candidates: List<SpecialEvent>,
    weddings: List<SpecialEvent>,
    onDismiss: () -> Unit,
    onSave: (List<PersonLink>) -> Unit,
) {
    val name = person.personName ?: person.title
    var sentence by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf(0) }
    var ticked by rememberSaveable { mutableStateOf<List<Long>>(emptyList()) }
    var query by rememberSaveable { mutableStateOf("") }
    var wedding by rememberSaveable { mutableStateOf<Long?>(null) }

    val batch = remember(sentence, linkCandidates) { MultiLinkText.resolve(sentence, linkCandidates) }
    val completions = remember(sentence, linkCandidates) { MultiLinkText.completions(sentence, linkCandidates).take(MAX_COMPLETIONS) }
    val typing = sentence.substringAfterLast(',').substringAfterLast('،').substringAfterLast(';').substringAfterLast('\n').trim()
    val typedLinks = batch.resolved.map { it.linkFor(person.id) }
    val pickedLinks = ticked.map { other ->
        when (kind) {
            0 -> PersonLink(person.id, other, LinkKind.PARENT)
            1 -> PersonLink(other, person.id, LinkKind.PARENT)
            2 -> PersonLink(person.id, other, LinkKind.SPOUSE, wedding)
            else -> PersonLink(person.id, other, LinkKind.SAME)
        }
    }
    val all = (typedLinks + pickedLinks).distinctBy { Triple(it.fromId, it.toId, it.kind) }
    val shown = candidates.filter { query.isBlank() || (it.personName ?: it.title).contains(query.trim(), ignoreCase = true) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.ties_title, name), style = MaterialTheme.typography.titleLarge)

            Text(stringResource(R.string.ties_write_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            OutlinedTextField(
                value = sentence,
                onValueChange = { sentence = it },
                label = { Text(stringResource(R.string.ties_text_label)) },
                placeholder = { Text(stringResource(R.string.ties_text_hint)) },
                supportingText = { Text(stringResource(R.string.ties_text_help)) },
                modifier = Modifier.fillMaxWidth(),
            )
            if (completions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    completions.forEach { c ->
                        FilterChip(selected = false, onClick = { sentence = if (c.trimEnd().endsWith("של") || c.endsWith(" ") || c.trimEnd().endsWith("of")) c else "$c, " }, label = { Text(c.substringAfterLast(',').trim()) })
                    }
                }
            }
            batch.resolved.forEach { r ->
                Text("✓ " + stringResource(R.string.family_text_understood, name, r.word, r.candidate.name), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            batch.unclear.filter { it != typing }.forEach { u ->
                Text(stringResource(R.string.ties_unclear, u), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            if (typing.isNotEmpty() && batch.unclear.contains(typing) && completions.isEmpty()) {
                Text(stringResource(R.string.family_text_unclear), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(stringResource(R.string.ties_pick_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(R.string.family_kind_parent, R.string.family_kind_child, R.string.family_kind_spouse, R.string.family_kind_same).forEachIndexed { i, label ->
                    FilterChip(selected = kind == i, onClick = { kind = i }, label = { Text(stringResource(label)) })
                }
            }
            OutlinedTextField(query, { query = it }, label = { Text(stringResource(R.string.family_pick_person)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (candidates.isEmpty()) Text(stringResource(R.string.family_no_candidates), style = MaterialTheme.typography.bodyMedium)
            shown.take(MAX_SHOWN).forEach { e ->
                val on = e.id in ticked
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = on, role = Role.Checkbox) { checked -> ticked = if (checked) ticked + e.id else ticked - e.id },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(checked = on, onCheckedChange = null)
                    Text((Stickers.iconText(e.iconKey, "") + " " + (e.personName ?: e.title)).trim(), style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (shown.size > MAX_SHOWN) Text(stringResource(R.string.ties_more_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (kind == 2 && weddings.isNotEmpty()) {
                Text(stringResource(R.string.family_pick_wedding), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = wedding == null, onClick = { wedding = null }, label = { Text(stringResource(R.string.family_no_wedding)) })
                    weddings.forEach { w -> FilterChip(selected = wedding == w.id, onClick = { wedding = w.id }, label = { Text(w.title) }) }
                }
            }

            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            Text(
                if (all.isEmpty()) stringResource(R.string.ties_none_yet) else stringResource(R.string.ties_summary, all.size),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                Button(enabled = all.isNotEmpty(), onClick = { onSave(all) }) { Text(stringResource(R.string.family_save_link)) }
            }
            Spacer(Modifier.padding(2.dp))
        }
    }
}
