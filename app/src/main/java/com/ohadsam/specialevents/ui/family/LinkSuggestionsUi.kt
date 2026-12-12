package com.ohadsam.specialevents.ui.family

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.domain.family.LinkSuggestion
import com.ohadsam.specialevents.domain.family.SuggestionReason

/**
 * Ties the app understood from the ones that exist, each with a tick box: the user keeps the ones that are true and applies them in one tap.
 * Everything starts ticked; "hide" remembers the unticked ones so they are not offered again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkSuggestionsSheet(
    @androidx.annotation.StringRes titleRes: Int,
    suggestions: List<LinkSuggestion>,
    onApply: (List<LinkSuggestion>) -> Unit,
    onHide: (List<LinkSuggestion>) -> Unit,
    onDismiss: () -> Unit,
) {
    var ticked by remember(suggestions) { mutableStateOf(suggestions.map { it.key }.toSet()) }
    val chosen = suggestions.filter { it.key in ticked }
    val rest = suggestions.filter { it.key !in ticked }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
            if (suggestions.isEmpty()) {
                Text(stringResource(R.string.family_sug_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.family_sug_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { ticked = suggestions.map { it.key }.toSet() }) { Text(stringResource(R.string.family_sug_all)) }
                    TextButton(onClick = { ticked = emptySet() }) { Text(stringResource(R.string.family_sug_none_ticked)) }
                }
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(suggestions, key = { it.key }) { s ->
                        val on = s.key in ticked
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = on, role = Role.Checkbox, onValueChange = { ticked = if (on) ticked - s.key else ticked + s.key }),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = on, onCheckedChange = null)
                            Text(describe(s), Modifier.padding(start = 12.dp).weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Button(onClick = { onApply(chosen); onDismiss() }, enabled = chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.family_sug_apply, chosen.size))
                }
                if (rest.isNotEmpty()) TextButton(onClick = { onHide(rest); onDismiss() }) { Text(stringResource(R.string.family_sug_hide, rest.size)) }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        }
    }
}

@Composable
private fun describe(s: LinkSuggestion): String = when (s.reason) {
    SuggestionReason.CO_PARENT -> stringResource(R.string.family_sug_coparent, s.aName, s.bName, s.otherName)
    SuggestionReason.RELATION_TEXT -> stringResource(R.string.family_sug_relation_text, s.aName, s.otherName)
}
