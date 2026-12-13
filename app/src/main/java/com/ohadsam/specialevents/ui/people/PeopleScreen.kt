package com.ohadsam.specialevents.ui.people

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.people.Person
import com.ohadsam.specialevents.domain.people.PersonCard
import com.ohadsam.specialevents.ui.common.AppIcons
import com.ohadsam.specialevents.ui.common.EventAvatar
import com.ohadsam.specialevents.ui.common.Illustration
import com.ohadsam.specialevents.ui.common.labelRes
import com.ohadsam.specialevents.ui.help.HelpButton
import com.ohadsam.specialevents.ui.help.HelpTopic
import com.ohadsam.specialevents.ui.theme.SpecialEventsTheme
import com.ohadsam.specialevents.ui.upcoming.countdownText

/** All person cards, as combined cards or as a flat list of their dates; with search and a button to add a card. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeopleScreen(viewModel: PeopleViewModel, onOpenFamily: () -> Unit, onOpenPerson: (Long) -> Unit, onOpenEvent: (Long) -> Unit, onShareDates: () -> Unit, onImportOther: (android.net.Uri) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val openFile = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.importFile(it) { onImportOther(it) } }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.people_title)) },
                actions = {
                    IconButton(onClick = onOpenFamily) { Icon(AppIcons.FamilyTree, contentDescription = stringResource(R.string.family_title)) }
                    HelpButton(HelpTopic.PEOPLE)
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(AppIcons.Export, contentDescription = stringResource(R.string.people_export_all)) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            if (state.total > 0) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.people_export_vcard)) }, onClick = {
                                    menu = false
                                    failed = !PersonActions.shareVCard(context, state.cards.map { it.card }, state.settings.calendarMode, java.time.LocalDate.now())
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.people_export_dates)) }, onClick = { menu = false; onShareDates() })
                            }
                            DropdownMenuItem(text = { Text(stringResource(R.string.people_import_file)) }, onClick = {
                                menu = false
                                openFile.launch(arrayOf("text/x-vcard", "text/vcard", "text/directory", "application/json", "text/plain", "application/octet-stream"))
                            })
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) { Icon(AppIcons.Add, contentDescription = stringResource(R.string.people_add)) }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                state.total == 0 -> Empty()
                else -> {
                    FamilyTreeCard(onOpenFamily)
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::setQuery,
                        label = { Text(stringResource(R.string.people_search_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                    Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = state.view == PeopleView.CARDS, onClick = { viewModel.setView(PeopleView.CARDS) }, label = { Text(stringResource(R.string.people_view_cards)) })
                        FilterChip(selected = state.view == PeopleView.DATES, onClick = { viewModel.setView(PeopleView.DATES) }, label = { Text(stringResource(R.string.people_view_dates)) })
                    }
                    if (state.cards.isEmpty()) {
                        Text(stringResource(R.string.people_none_found), Modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (state.view == PeopleView.CARDS) {
                        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.cards, key = { it.card.person.id }) { row -> CardItem(row, onClick = { onOpenPerson(row.card.person.id) }) }
                        }
                    } else {
                        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(state.dates, key = { it.item.event.id }) { row -> DateItem(row, onClick = { onOpenEvent(row.item.event.id) }) }
                        }
                    }
                }
            }
        }
    }
    state.notice?.let { n ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = viewModel::noticeShown,
            text = { Text(if (n.unreadable) stringResource(R.string.people_import_none) else stringResource(R.string.people_import_done, n.cards, n.dates)) },
            confirmButton = { androidx.compose.material3.TextButton(onClick = viewModel::noticeShown) { Text(stringResource(R.string.action_ok)) } },
        )
    }
    if (failed) {
        androidx.compose.material3.AlertDialog(onDismissRequest = { failed = false }, text = { Text(stringResource(R.string.person_no_app)) }, confirmButton = { androidx.compose.material3.TextButton(onClick = { failed = false }) { Text(stringResource(R.string.action_ok)) } })
    }
    if (creating) {
        PersonEditDialog(
            initial = Person(name = ""),
            readContact = viewModel::readContact,
            onDismiss = { creating = false },
            onSave = {
                creating = false
                viewModel.save(it)
            },
        )
    }
}

@Composable
private fun Empty() {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Illustration(R.drawable.il_onboarding_4, 160.dp)
        Text(stringResource(R.string.people_empty_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.people_empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun CardItem(row: CardRow, onClick: () -> Unit) {
    val card = row.card
    Card(Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PersonAvatar(card, 56.dp)
            Column(Modifier.weight(1f)) {
                Text(card.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.people_dates_count, card.events.size) + (card.person.relation?.let { " · $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                row.next?.let { Text(stringResource(it.event.type.labelRes()) + " · " + countdownText(it.daysUntil), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
            }
        }
    }
}

@Composable
private fun DateItem(row: DateRow, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PersonAvatar(row.card, 48.dp)
            Column(Modifier.weight(1f)) {
                Text(row.card.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(stringResource(row.item.event.type.labelRes()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(countdownText(row.item.daysUntil), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
internal fun PersonAvatar(card: PersonCard, size: androidx.compose.ui.unit.Dp) {
    EventAvatar(card.photoUri, "👤", MaterialTheme.colorScheme.primaryContainer, size)
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun PeopleLightPreview() {
    SpecialEventsTheme(darkTheme = false) { Column { Empty(); CardItem(CardRow(PersonCard(Person(name = "דנה לוי"), emptyList()), null), onClick = {}) } }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
private fun PeopleDarkPreview() {
    SpecialEventsTheme(darkTheme = true) { Column { Empty(); CardItem(CardRow(PersonCard(Person(name = "דנה לוי"), emptyList()), null), onClick = {}) } }
}

/** The family tree, offered right on the people list so nobody has to know it lives in the settings. */
@Composable
private fun FamilyTreeCard(onOpen: () -> Unit) {
    Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpen)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(AppIcons.FamilyTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.family_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.people_tree_card_body), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(AppIcons.ChevronEnd, contentDescription = null)
        }
    }
}
