package com.ohadsam.specialevents.ui.people

import com.ohadsam.specialevents.ui.common.iconText
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ohadsam.specialevents.domain.SpecialEvent
import com.ohadsam.specialevents.domain.people.PersonGroups
import com.ohadsam.specialevents.ui.common.defaultEmoji

/**
 * Checkbox rows for picking events, with one header per person who has several dates: tapping the header selects or clears all
 * of that person's dates at once. [trailing] adds a note after a row (e.g. "already here").
 */
@Composable
fun GroupedEventRows(
    events: List<SpecialEvent>,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onToggleMany: (List<Long>) -> Unit,
    trailing: @Composable (SpecialEvent) -> Unit = {},
) {
    PersonGroups.of(events).forEach { group ->
        val grouped = group.name != null && group.events.size > 1
        if (grouped) {
            val count = group.events.count { it.id in selected }
            val state = when (count) {
                0 -> ToggleableState.Off
                group.events.size -> ToggleableState.On
                else -> ToggleableState.Indeterminate
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Checkbox) { onToggleMany(group.events.map { it.id }) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TriStateCheckbox(state = state, onClick = null)
                Text("👤 " + group.name, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("$count/${group.events.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        group.events.forEach { e ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = if (grouped) 24.dp else 0.dp).toggleable(value = e.id in selected, role = Role.Checkbox, onValueChange = { onToggle(e.id) }),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Checkbox(checked = e.id in selected, onCheckedChange = null)
                Text(e.iconText() + " " + e.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                trailing(e)
            }
        }
    }
}
