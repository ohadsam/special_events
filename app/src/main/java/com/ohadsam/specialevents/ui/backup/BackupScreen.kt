package com.ohadsam.specialevents.ui.backup

import com.ohadsam.specialevents.ui.common.AppIcons
import com.ohadsam.specialevents.ui.help.HelpTopic
import com.ohadsam.specialevents.ui.help.HelpButton
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.ui.common.defaultEmoji
import com.ohadsam.specialevents.ui.people.GroupedEventRows
import com.ohadsam.specialevents.backup.BackupFiles
import com.ohadsam.specialevents.domain.backup.BackupCodec
import com.ohadsam.specialevents.domain.backup.BackupCrypto
import com.ohadsam.specialevents.domain.backup.BackupRetention
import com.ohadsam.specialevents.domain.backup.CsvField
import com.ohadsam.specialevents.domain.backup.CsvImport
import com.ohadsam.specialevents.domain.backup.ImportMode

/** Save, restore and share: a JSON backup of everything, and the installed app itself for passing on to someone else. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(viewModel: BackupViewModel, onBack: () -> Unit, openUri: String? = null, onShareEvents: () -> Unit = {}) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val openCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) viewModel.loadCsv(uri) }
    val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri -> if (uri != null) viewModel.setFolder(uri) }
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var encrypt by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val passwordOk = !encrypt || (password.length >= BackupCrypto.MIN_PASSWORD && password == confirm)
    val kind = if (encrypt) ExportKind.ENCRYPTED else ExportKind.BACKUP
    fun secret(): CharArray? = if (encrypt) password.toCharArray() else null
    val saveBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.BACKUP.mime)) { uri -> if (uri != null) viewModel.exportTo(uri, ExportKind.BACKUP, null) }
    val saveEncrypted = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.ENCRYPTED.mime)) { uri -> if (uri != null) secret()?.let { viewModel.exportTo(uri, ExportKind.ENCRYPTED, it) } ?: viewModel.passwordLost() }
    val saveIcs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.ICS.mime)) { uri -> if (uri != null) viewModel.exportTo(uri, ExportKind.ICS, null) }
    val saveCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportKind.CSV.mime)) { uri -> if (uri != null) viewModel.exportTo(uri, ExportKind.CSV, null) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) viewModel.load(uri) }
    LaunchedEffect(openUri) { openUri?.let { viewModel.load(android.net.Uri.parse(it)) } }
    val message = state.message
    val messageText = message?.let { stringResource(it.res, *it.args.toTypedArray()) }
    LaunchedEffect(messageText) {
        if (messageText != null) {
            snackbar.showSnackbar(messageText)
            viewModel.messageShown()
        }
    }

    fun share(file: java.io.File, mime: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM, BackupFiles.uriFor(context, file)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
    val backupChooser = stringResource(R.string.backup_share_chooser)
    val apkChooser = stringResource(R.string.share_app_chooser)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = stringResource(R.string.action_back)) } },
                actions = { HelpButton(HelpTopic.BACKUP) },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            Heading(R.string.migrate_title)
            Text(stringResource(R.string.migrate_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(
                onClick = { viewModel.prepareShare(ExportKind.TRANSFER, null) { share(it, ExportKind.TRANSFER.mime, backupChooser) } },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.migrate_send)) }
            OutlinedButton(
                onClick = { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(stringResource(R.string.migrate_receive)) }

            Heading(R.string.backup_section_save)
            Text(stringResource(R.string.backup_privacy), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.backup_encrypt), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = encrypt, onCheckedChange = { encrypt = it })
            }
            if (encrypt) {
                OutlinedTextField(
                    password, { password = it }, label = { Text(stringResource(R.string.backup_password)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    confirm, { confirm = it }, label = { Text(stringResource(R.string.backup_password_again)) }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = confirm.isNotEmpty() && confirm != password, modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.backup_password_warning, BackupCrypto.MIN_PASSWORD), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = { if (encrypt) saveEncrypted.launch(viewModel.suggestedName(kind)) else saveBackup.launch(viewModel.suggestedName(kind)) },
                enabled = !state.busy && passwordOk,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.backup_save_file)) }
            OutlinedButton(
                onClick = { viewModel.prepareShare(kind, secret()) { share(it, kind.mime, backupChooser) } },
                enabled = !state.busy && passwordOk,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.backup_share)) }

            Heading(R.string.export_section)
            Text(stringResource(R.string.export_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { saveIcs.launch(viewModel.suggestedName(ExportKind.ICS)) }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.export_ics)) }
                OutlinedButton(onClick = { saveCsv.launch(viewModel.suggestedName(ExportKind.CSV)) }, enabled = !state.busy, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.export_csv)) }
            }

            OutlinedButton(onClick = onShareEvents, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.backup_share_events)) }

            Heading(R.string.backup_auto_title)
            Text(stringResource(R.string.backup_auto_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { pickFolder.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (settings.autoBackupFolder.isBlank()) stringResource(R.string.backup_auto_pick) else stringResource(R.string.backup_auto_folder, folderName(settings.autoBackupFolder)))
            }
            if (settings.autoBackupFolder.isNotBlank()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 7, 30).forEach { d -> FilterChip(selected = settings.autoBackupDays == d, onClick = { viewModel.setAutoDays(d) }, label = { Text(stringResource(intervalLabel(d))) }) }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 10).forEach { k -> FilterChip(selected = settings.autoBackupKeep == k, onClick = { viewModel.setAutoKeep(k) }, label = { Text(stringResource(R.string.backup_auto_keep, k)) }) }
                }
                OutlinedButton(onClick = viewModel::backupNow, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.backup_auto_now)) }
            }
            val stale = BackupRetention.isStale(settings.lastBackupAt, System.currentTimeMillis(), STALE_DAYS, hasEvents = true)
            Text(
                lastBackupText(settings.lastBackupAt, settings.lastBackupError),
                style = MaterialTheme.typography.bodySmall,
                color = if (stale || settings.lastBackupError.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Heading(R.string.backup_section_restore)
            Text(stringResource(R.string.backup_restore_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = { openCsv.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "application/vnd.ms-excel")) },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.csv_import_action)) }
            OutlinedButton(onClick = { open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.backup_restore_file))
            }

            Heading(R.string.share_app_title)
            Text(stringResource(R.string.share_app_desc), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = { viewModel.prepareApk { share(it, "application/vnd.android.package-archive", apkChooser) } },
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.share_app_action)) }
        }
    }

    if (state.needPassword) PasswordDialog(onSubmit = viewModel::submitPassword, onCancel = viewModel::cancelPassword)

    state.csv?.let { draft ->
        CsvMappingDialog(draft, onPick = viewModel::setCsvColumn, onConfirm = viewModel::confirmCsv, onCancel = viewModel::cancelCsv)
    }

    state.pending?.let { pending ->
        val shared = pending.kind != BackupCodec.KIND_BACKUP && pending.kind != BackupCodec.KIND_TRANSFER
        val fromCsv = pending.kind == BackupCodec.KIND_CSV
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text(stringResource(if (fromCsv) R.string.csv_import_title else if (shared) R.string.share_import_title else R.string.backup_import_title)) },
            text = {
                Column(Modifier.heightIn(max = IMPORT_DIALOG_MAX_HEIGHT.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (fromCsv) {
                            stringResource(R.string.csv_import_summary, pending.data.events.size)
                        } else if (shared) {
                            stringResource(R.string.share_import_summary, pending.data.events.size)
                        } else {
                            stringResource(R.string.backup_import_summary, pending.preview.newEvents, pending.preview.duplicateEvents, pending.preview.newTemplates)
                        },
                    )
                    if (shared) pending.sender?.let { Text(stringResource(R.string.share_import_from, it), style = MaterialTheme.typography.labelLarge) }
                    if (pending.skipped > 0) Text(stringResource(R.string.backup_import_skipped, pending.skipped), color = MaterialTheme.colorScheme.error)
                    GroupedEventRows(pending.data.events, pending.selected, onToggle = viewModel::toggleImportEvent, onToggleMany = viewModel::toggleImportMany) { e ->
                        if (e.id in pending.existing) Text(stringResource(R.string.import_exists), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                    if (pending.data.settings.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(selected = pending.withSettings, role = Role.Checkbox, onClick = viewModel::toggleImportSettings),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(checked = pending.withSettings, onCheckedChange = null)
                            Text(stringResource(R.string.import_with_settings), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    if (pending.data.eventPhotos.isNotEmpty() || pending.data.personPhotos.isNotEmpty()) {
                        Text(stringResource(R.string.import_with_photos, pending.data.eventPhotos.size + pending.data.personPhotos.size), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!shared) {
                        ModeRow(ImportMode.MERGE, R.string.backup_mode_merge, pending.mode == ImportMode.MERGE, viewModel::setMode)
                        ModeRow(ImportMode.REPLACE, R.string.backup_mode_replace, pending.mode == ImportMode.REPLACE, viewModel::setMode)
                        if (pending.mode == ImportMode.REPLACE) {
                            Text(stringResource(R.string.backup_replace_warning, pending.preview.existingEvents), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(stringResource(R.string.backup_import_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmImport, enabled = pending.selected.isNotEmpty()) {
                    Text(stringResource(if (shared) R.string.share_import_action else R.string.backup_import_action))
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelImport) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

private const val IMPORT_DIALOG_MAX_HEIGHT = 440
private const val STALE_DAYS = 30

private fun intervalLabel(days: Int) = when (days) {
    0 -> R.string.backup_auto_off
    1 -> R.string.backup_auto_daily
    7 -> R.string.backup_auto_weekly
    else -> R.string.backup_auto_monthly
}

/** The last path segment of the picked folder, readable ("Documents/backups"). */
private fun folderName(uri: String): String = android.net.Uri.decode(uri.substringAfterLast("%3A", uri.substringAfterLast('/')))

@Composable
private fun lastBackupText(at: Long, error: String): String = when {
    error.isNotEmpty() -> stringResource(R.string.backup_auto_error_line, error)
    at <= 0 -> stringResource(R.string.backup_auto_never)
    else -> stringResource(R.string.backup_auto_last, java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(at), java.time.ZoneId.systemDefault()).format(LAST_FORMAT))
}

private val LAST_FORMAT: java.time.format.DateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("d.M.yyyy HH:mm")

/** Says which column of the spreadsheet is the name, the date and so on; the first row's values are shown so it is easy to tell. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CsvMappingDialog(draft: CsvDraft, onPick: (CsvField, Int?) -> Unit, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val sample = draft.rows.first()
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.csv_map_title, draft.rows.size)) },
        text = {
            Column(Modifier.heightIn(max = IMPORT_DIALOG_MAX_HEIGHT.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.csv_map_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CsvField.entries.forEach { field ->
                    val chosen = draft.mapping.columns[field]
                    Text(stringResource(csvFieldLabel(field)), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = chosen == null, onClick = { onPick(field, null) }, label = { Text(stringResource(R.string.csv_map_none)) })
                        draft.header.take(CSV_MAX_COLUMNS).forEachIndexed { i, name -> FilterChip(selected = chosen == i, onClick = { onPick(field, i) }, label = { Text(name.ifBlank { "#${i + 1}" }) }) }
                    }
                    if (chosen != null) Text(stringResource(R.string.csv_map_sample, sample.getOrNull(chosen).orEmpty()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirm, enabled = CsvImport.isUsable(draft.mapping)) { Text(stringResource(R.string.csv_map_continue)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private const val CSV_MAX_COLUMNS = 30

private fun csvFieldLabel(f: CsvField) = when (f) {
    CsvField.TITLE -> R.string.csvfield_title
    CsvField.DATE -> R.string.csvfield_date
    CsvField.TYPE -> R.string.csvfield_type
    CsvField.PHONE -> R.string.sharefield_contact
    CsvField.EMAIL -> R.string.csvfield_email
    CsvField.NOTES -> R.string.sharefield_notes
    CsvField.TAGS -> R.string.sharefield_tags
    CsvField.BASIS -> R.string.csvfield_basis
    CsvField.YEAR -> R.string.csvfield_year
    CsvField.MONTH -> R.string.csvfield_month
    CsvField.DAY -> R.string.csvfield_day
}

@Composable
private fun PasswordDialog(onSubmit: (CharArray) -> Unit, onCancel: () -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.backup_password_title)) },
        text = {
            OutlinedTextField(
                password, { password = it }, label = { Text(stringResource(R.string.backup_password)) }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onSubmit(password.toCharArray()) }, enabled = password.isNotEmpty()) { Text(stringResource(R.string.backup_password_open)) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun Heading(res: Int) = Text(stringResource(res), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

@Composable
private fun ModeRow(mode: ImportMode, label: Int, selected: Boolean, onSelect: (ImportMode) -> Unit) {
    Row(Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(mode) }), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(end = 8.dp))
        Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
    }
}
