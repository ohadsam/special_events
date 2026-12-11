package com.ohadsam.specialevents.ui.groups

import com.ohadsam.specialevents.ui.common.AppIcons
import com.ohadsam.specialevents.ui.common.Illustration
import com.ohadsam.specialevents.ui.help.HelpTopic
import com.ohadsam.specialevents.ui.help.HelpButton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ohadsam.specialevents.R

/** All groups with their member counts; tap one to edit it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(viewModel: GroupsViewModel, onBack: () -> Unit, onOpenGroup: (Long) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.groups_title)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(AppIcons.Back, contentDescription = stringResource(R.string.action_back)) } },
                actions = { HelpButton(HelpTopic.GROUPS) },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onOpenGroup(0) },
                icon = { Icon(AppIcons.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.groups_new)) },
            )
        },
    ) { padding ->
        if (state.loading) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (state.rows.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Illustration(R.drawable.il_no_groups, 140.dp)
                        Text(stringResource(R.string.groups_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            itemsIndexed(state.rows, key = { _, row -> row.group.id }) { index, row ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable { onOpenGroup(row.group.id) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    GroupBadge(row.group.emoji, row.group.colorArgb)
                    Column(Modifier.weight(1f)) {
                        Text(row.group.name, style = MaterialTheme.typography.titleMedium)
                        Text(stringResource(R.string.groups_members, row.members), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.move(row.group.id, -1) }, enabled = index > 0) {
                        Icon(AppIcons.ChevronUp, contentDescription = stringResource(R.string.groups_move_up, row.group.name))
                    }
                    IconButton(onClick = { viewModel.move(row.group.id, 1) }, enabled = index < state.rows.lastIndex) {
                        Icon(AppIcons.ChevronDown, contentDescription = stringResource(R.string.groups_move_down, row.group.name))
                    }
                }
            }
        }
    }
}

/** The group's emoji on its colour. */
@Composable
fun GroupBadge(emoji: String?, colorArgb: Int?, size: Int = 44) {
    val bg = colorArgb?.let { Color(it).copy(alpha = BADGE_ALPHA) } ?: MaterialTheme.colorScheme.secondaryContainer
    Box(Modifier.size(size.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(emoji ?: "👥", style = MaterialTheme.typography.titleLarge)
    }
}

private const val BADGE_ALPHA = 0.3f
