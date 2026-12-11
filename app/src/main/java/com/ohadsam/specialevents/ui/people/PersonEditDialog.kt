package com.ohadsam.specialevents.ui.people

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.people.Person
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Create or edit a person card. [readContact] reads what the system contact picker returned (no permission needed). */
@Composable
fun PersonEditDialog(
    initial: Person,
    readContact: (android.net.Uri, (String, String?, String?, String, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Person) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var gender by rememberSaveable { mutableStateOf(initial.gender) }
    var phone by rememberSaveable { mutableStateOf(initial.phone.orEmpty()) }
    var email by rememberSaveable { mutableStateOf(initial.email.orEmpty()) }
    var relation by rememberSaveable { mutableStateOf(initial.relation.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(initial.notes.orEmpty()) }
    var lookup by rememberSaveable { mutableStateOf(initial.contactLookupUri) }
    var photo by rememberSaveable { mutableStateOf(initial.photoUri) }
    var nameError by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Photos copied from the gallery during this dialog; the ones not kept are deleted when it closes.
    val picked = remember { mutableListOf<String>() }
    fun discardUnused(keep: String?) {
        picked.filter { it != keep }.forEach { com.ohadsam.specialevents.contacts.PhotoStore.delete(it) }
        picked.clear()
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            scope.launch {
                val saved = withContext(Dispatchers.IO) { com.ohadsam.specialevents.contacts.PhotoStore.saveFrom(context, it) }
                if (saved != null) {
                    photo?.takeIf { old -> old in picked }?.let { old -> com.ohadsam.specialevents.contacts.PhotoStore.delete(old); picked.remove(old) }
                    picked += saved
                    photo = saved
                }
            }
        }
    }
    val pickContact = rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
        uri?.let {
            readContact(it) { pickedName, pickedPhone, pickedEmail, pickedLookup, pickedPhoto ->
                if (name.isBlank()) name = pickedName
                pickedPhone?.let { p -> phone = p }
                pickedEmail?.let { e -> email = e }
                lookup = pickedLookup
                if (photo == null) photo = pickedPhoto
            }
        }
    }
    AlertDialog(
        onDismissRequest = { discardUnused(null); onDismiss() },
        title = { Text(stringResource(if (initial.id == 0L) R.string.person_new_title else R.string.person_edit_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it; nameError = false },
                    label = { Text(stringResource(R.string.person_field_name)) },
                    isError = nameError,
                    supportingText = if (nameError) ({ Text(stringResource(R.string.person_name_required)) }) else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = gender == Gender.MALE, onClick = { gender = if (gender == Gender.MALE) null else Gender.MALE }, label = { Text(stringResource(R.string.gender_male)) })
                    FilterChip(selected = gender == Gender.FEMALE, onClick = { gender = if (gender == Gender.FEMALE) null else Gender.FEMALE }, label = { Text(stringResource(R.string.gender_female)) })
                }
                OutlinedTextField(phone, { phone = it }, label = { Text(stringResource(R.string.person_field_phone)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text(stringResource(R.string.person_field_email)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickPhoto.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                        Text(stringResource(if (photo == null) R.string.person_photo_pick else R.string.person_photo_change))
                    }
                    if (photo != null) TextButton(onClick = { photo = null }) { Text(stringResource(R.string.person_photo_remove)) }
                }
                OutlinedButton(onClick = { pickContact.launch(null) }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(if (lookup == null) R.string.person_link_contact else R.string.person_relink_contact))
                }
                if (lookup != null) TextButton(onClick = { lookup = null }) { Text(stringResource(R.string.person_unlink_contact)) }
                OutlinedTextField(relation, { relation = it }, label = { Text(stringResource(R.string.person_field_relation)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text(stringResource(R.string.person_field_notes)) }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank()) {
                    nameError = true
                } else {
                    discardUnused(photo)
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            gender = gender,
                            phone = phone.trim().ifEmpty { null },
                            email = email.trim().ifEmpty { null },
                            relation = relation.trim().ifEmpty { null },
                            notes = notes.trim().ifEmpty { null },
                            contactLookupUri = lookup,
                            photoUri = photo,
                        ),
                    )
                }
            }) { Text(stringResource(R.string.action_save)) }
        },
        dismissButton = { TextButton(onClick = { discardUnused(null); onDismiss() }) { Text(stringResource(R.string.action_cancel)) } },
    )
}
