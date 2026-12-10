package com.ohadsam.specialevents.ui.upcoming

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.data.prefs.CalendarMode
import com.ohadsam.specialevents.domain.UpcomingItem
import com.ohadsam.specialevents.ui.common.EventAvatar
import com.ohadsam.specialevents.ui.common.badgeRes
import com.ohadsam.specialevents.ui.common.dateLabel
import com.ohadsam.specialevents.ui.common.defaultEmoji
import com.ohadsam.specialevents.ui.common.labelRes

private val AVATAR_COMPACT = 36.dp
private val AVATAR_TILE = 64.dp

/** A group heading that folds and unfolds its events; the arrow shows the current state and the whole row is the touch target. */
@Composable
fun GroupHeader(title: String, collapsed: Boolean, foldable: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (collapsed) R.string.group_expand else R.string.group_collapse)
    val base = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    Row(
        (if (foldable) base.clickable(onClickLabel = label, role = Role.Button, onClick = onToggle) else base).padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        if (foldable) Icon(if (collapsed) Icons.Outlined.ExpandMore else Icons.Outlined.ExpandLess, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

/** One line per event: small badge, name, number of years, and the countdown. For long lists. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactRow(item: UpcomingItem, mode: CalendarMode, greeted: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?) {
    val event = item.event
    val accent = event.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primaryContainer
    OutlinedCard(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EventAvatar(event.photoUri, event.iconKey ?: event.type.defaultEmoji(), accent, AVATAR_COMPACT, badge = event.type.badgeRes().takeIf { event.iconKey == null })
            Column(Modifier.weight(1f)) {
                Text(event.title + if (greeted) " ✓" else "", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    stringResource(event.type.labelRes()) + " · " + dateLabel(item.date, item.hebrew, mode),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                CountdownPill(item.daysUntil)
                NumberChip(item)
            }
        }
    }
}

/** A tile for the two-column grid: big badge, name, the number of years in a chip, the date and the countdown. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GridTile(item: UpcomingItem, mode: CalendarMode, greeted: Boolean, onClick: () -> Unit, onLongClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val event = item.event
    val accent = event.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primaryContainer
    OutlinedCard(modifier.semantics(mergeDescendants = true) {}.combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            EventAvatar(event.photoUri, event.iconKey ?: event.type.defaultEmoji(), accent, AVATAR_TILE, badge = event.type.badgeRes().takeIf { event.iconKey == null })
            Text(
                event.title + if (greeted) " ✓" else "",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            NumberChip(item)
            Text(
                dateLabel(item.date, item.hebrew, mode),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            CountdownPill(item.daysUntil)
        }
    }
}
