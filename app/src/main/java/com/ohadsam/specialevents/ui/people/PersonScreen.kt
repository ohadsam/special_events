package com.ohadsam.specialevents.ui.people

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.UpcomingItem
import com.ohadsam.specialevents.ui.common.AppIcons
import com.ohadsam.specialevents.ui.common.EventUnavailable
import com.ohadsam.specialevents.ui.common.badgeRes
import com.ohadsam.specialevents.ui.common.labelRes
import com.ohadsam.specialevents.ui.family.FamilyText
import com.ohadsam.specialevents.ui.help.HelpButton
import com.ohadsam.specialevents.ui.help.HelpTopic
import com.ohadsam.specialevents.ui.upcoming.countdownText
import java.time.LocalDate

/**
 * One person: contact details with one-tap call / WhatsApp / e-mail / address book, every date of theirs on one card (or each on
 * its own line), adding a date, export (vCard, the dates as a file) and management of the card.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonScreen(
    viewModel: PersonViewModel,
    peopleModel: PeopleViewModel,
    onBack: () -> Unit,
    onOpenEvent: (Long) -> Unit,
    onAddDate: () -> Unit,
    onShareDates: (List<Long>) -> Unit,
    onOpenTree: (Long) -> Unit,
    onAddTie: (Long) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.deleted) { if (state.deleted) onBack() }
    val card = state.card
    val mode = state.settings.calendarMode
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.person_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = stringResource(R.string.action_back)) } },
                actions = {
                    HelpButton(HelpTopic.PEOPLE)
                    if (card != null) {
                        IconButton(onClick = { editing = true }) { Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.detail_edit)) }
                        androidx.compose.foundation.layout.Box {
                            IconButton(onClick = { menu = true }) { Icon(AppIcons.More, contentDescription = stringResource(R.string.action_more)) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.person_export_vcard)) }, onClick = {
                                    menu = false
                                    if (!PersonActions.shareVCard(context, listOf(card), mode, LocalDate.now())) failure = R.string.person_no_app
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.person_save_contact)) }, onClick = {
                                    menu = false
                                    if (!PersonActions.saveToContacts(context, card)) failure = R.string.person_no_app
                                })
                                DropdownMenuItem(text = { Text(stringResource(R.string.person_export_dates)) }, onClick = { menu = false; onShareDates(card.events.map { it.id }) })
                                DropdownMenuItem(text = { Text(stringResource(R.string.person_open_tree)) }, onClick = { menu = false; card.events.firstOrNull()?.let { onOpenTree(it.id) } })
                                DropdownMenuItem(text = { Text(stringResource(R.string.person_delete), color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; confirmDelete = true })
                            }
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (card == null) {
            EventUnavailable(state.loading, padding)
            return@Scaffold
        }
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PersonAvatar(card, 72.dp)
                Column {
                    Text(card.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    card.person.relation?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
            ContactSection(
                phone = card.phone,
                email = card.email,
                lookup = card.lookupUri,
                onCall = { phone -> if (!PersonActions.call(context, phone)) failure = R.string.person_no_app },
                onWhatsApp = { phone -> if (!PersonActions.whatsApp(context, phone, state.settings.countryCode)) failure = R.string.person_no_app },
                onMail = { mail -> if (!PersonActions.mail(context, mail)) failure = R.string.person_no_app },
                onContact = { uri -> if (!PersonActions.openContact(context, uri)) failure = R.string.person_no_app },
            )
            Section(stringResource(R.string.person_dates_title)) {
                if (card.events.isEmpty()) Text(stringResource(R.string.person_no_dates), color = MaterialTheme.colorScheme.onSurfaceVariant)
                card.events.forEach { e -> DateRow(e, state.next[e.id], mode, onClick = { onOpenEvent(e.id) }, onSplit = { viewModel.splitOff(e.id) }) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onAddDate) { Text(stringResource(R.string.person_add_date)) }
                    if (state.others.isNotEmpty()) OutlinedButton(onClick = { picking = true }) { Text(stringResource(R.string.person_add_existing)) }
                }
            }
            Section(stringResource(R.string.person_family_ties)) {
                if (state.ties.isEmpty()) Text(stringResource(R.string.person_no_ties), color = MaterialTheme.colorScheme.onSurfaceVariant)
                state.ties.forEach { t ->
                    Text(
                        when (t.kind) {
                            com.ohadsam.specialevents.domain.family.LinkKind.PARENT -> stringResource(if (t.mineIsFrom) R.string.family_link_parent_of else R.string.family_link_child_of, t.otherName)
                            else -> stringResource(R.string.family_link_spouse_of, t.otherName)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tieEvent = (card.events.firstOrNull { it.type in com.ohadsam.specialevents.domain.family.FamilyGraph.PERSON_TYPES } ?: card.events.firstOrNull())
                    Button(onClick = { tieEvent?.let { onAddTie(it.id) } }, enabled = tieEvent != null) { Text(stringResource(R.string.family_add_relation)) }
                    OutlinedButton(onClick = { tieEvent?.let { onOpenTree(it.id) } }, enabled = tieEvent != null) { Text(stringResource(R.string.person_open_tree)) }
                }
            }
            card.person.notes?.let { Section(stringResource(R.string.detail_section_notes)) { Text(it, style = MaterialTheme.typography.bodyLarge) } }
        }
    }
    if (editing && card != null) {
        PersonEditDialog(
            initial = card.person,
            readContact = peopleModel::readContact,
            onDismiss = { editing = false },
            onSave = {
                editing = false
                viewModel.save(it)
            },
        )
    }
    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            title = { Text(stringResource(R.string.person_add_existing)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    state.others.forEach { e ->
                        Text(
                            e.title + " · " + stringResource(e.type.labelRes()),
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                picking = false
                                viewModel.addExisting(e.id)
                            }.padding(vertical = 12.dp),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
    if (confirmDelete && card != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.person_delete_title, card.name)) },
            text = { Text(stringResource(R.string.person_delete_body, card.events.size)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(withDates = false)
                }) { Text(stringResource(R.string.person_delete_keep), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                Row {
                    if (card.events.isNotEmpty()) {
                        TextButton(onClick = {
                            confirmDelete = false
                            viewModel.delete(withDates = true)
                        }) { Text(stringResource(R.string.person_delete_all), color = MaterialTheme.colorScheme.error) }
                    }
                    TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
                }
            },
        )
    }
    failure?.let { res ->
        AlertDialog(onDismissRequest = { failure = null }, text = { Text(stringResource(res)) }, confirmButton = { TextButton(onClick = { failure = null }) { Text(stringResource(R.string.action_ok)) } })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContactSection(phone: String?, email: String?, lookup: String?, onCall: (String) -> Unit, onWhatsApp: (String) -> Unit, onMail: (String) -> Unit, onContact: (String) -> Unit) {
    if (phone == null && email == null && lookup == null) return
    Section(stringResource(R.string.person_contact_title)) {
        phone?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        email?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            phone?.let {
                OutlinedButton(onClick = { onCall(it) }) { Text(stringResource(R.string.detail_call)) }
                OutlinedButton(onClick = { onWhatsApp(it) }) { Text(stringResource(R.string.person_whatsapp)) }
            }
            email?.let { OutlinedButton(onClick = { onMail(it) }) { Text(stringResource(R.string.person_email)) } }
            lookup?.let { OutlinedButton(onClick = { onContact(it) }) { Text(stringResource(R.string.detail_open_contact)) } }
        }
    }
}

@Composable
private fun DateRow(e: SpecialEvent, next: UpcomingItem?, mode: com.ohadsam.specialevents.data.prefs.CalendarMode, onClick: () -> Unit, onSplit: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(e.type.badgeRes()), contentDescription = null, modifier = Modifier.size(40.dp))
        Column(Modifier.weight(1f)) {
            Text(e.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                listOfNotNull(stringResource(e.type.labelRes()), FamilyText.date(e.origin, mode)).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            next?.let { Text(countdownText(it.daysUntil), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary) }
        }
        androidx.compose.foundation.layout.Box {
            IconButton(onClick = { menu = true }) { Icon(AppIcons.More, contentDescription = stringResource(R.string.action_more)) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.person_split_off)) }, onClick = { menu = false; onSplit() })
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}
