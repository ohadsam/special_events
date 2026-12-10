package com.ohadsam.specialevents.ui.upcoming

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ohadsam.specialevents.R
import com.ohadsam.specialevents.calendar.DateRules
import com.ohadsam.specialevents.calendar.ParshaNames
import com.ohadsam.specialevents.calendar.SpecialAge
import com.ohadsam.specialevents.calendar.Tier
import com.ohadsam.specialevents.data.prefs.CalendarMode
import com.ohadsam.specialevents.domain.EventTimeline
import com.ohadsam.specialevents.domain.EventType
import com.ohadsam.specialevents.domain.Gender
import com.ohadsam.specialevents.domain.ItemKind
import com.ohadsam.specialevents.domain.UpcomingItem

import com.ohadsam.specialevents.ui.common.EventAvatar
import com.ohadsam.specialevents.ui.common.dateLabel
import com.ohadsam.specialevents.ui.common.defaultEmoji
import com.ohadsam.specialevents.ui.common.gregorianShort
import com.ohadsam.specialevents.ui.common.badgeRes
import com.ohadsam.specialevents.ui.common.labelRes
import com.ohadsam.specialevents.ui.common.pulse
import com.ohadsam.specialevents.ui.common.sheenOnce
import com.ohadsam.specialevents.ui.theme.OnSpecialAmber
import com.ohadsam.specialevents.ui.theme.SpecialAmber
import com.ohadsam.specialevents.ui.theme.SpecialAmberDark

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EventCard(
    item: UpcomingItem,
    mode: CalendarMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    greeted: Boolean = false,
    /** When given, a long press offers "show in calendar" (the secondary action). */
    onShowInCalendar: (() -> Unit)? = null,
    inIsrael: Boolean = true,
    rules: DateRules = DateRules(),
) {
    var menu by remember { mutableStateOf(false) }
    val longLabel = stringResource(R.string.card_more_actions)
    Box {
        OutlinedCard(
            modifier = modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.combinedClickable(
                onClick = onClick,
                onLongClickLabel = longLabel,
                onLongClick = onShowInCalendar?.let { { menu = true } },
            ),
        ) { CardBody(item, mode, greeted, inIsrael, rules) }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.card_show_in_calendar)) },
                onClick = {
                    menu = false
                    onShowInCalendar?.invoke()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.card_open)) },
                onClick = {
                    menu = false
                    onClick()
                },
            )
        }
    }
}

@Composable
private fun CardBody(item: UpcomingItem, mode: CalendarMode, greeted: Boolean, inIsrael: Boolean, rules: DateRules) {
    val event = item.event
    val mitzvah = remember(event, inIsrael, rules) {
        if (item.kind == ItemKind.OCCURRENCE && event.showMitzvah && event.gender == Gender.MALE) EventTimeline.mitzvahInfo(event, inIsrael, rules) else null
    }
    val accent = event.colorArgb?.let { Color(it) } ?: MaterialTheme.colorScheme.primaryContainer
    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        EventAvatar(event.photoUri, event.iconKey ?: event.type.defaultEmoji(), accent, 52.dp, badge = event.type.badgeRes().takeIf { event.iconKey == null })
        Column(Modifier.weight(1f)) {
            Text(event.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (item.kind == ItemKind.MITZVAH) kindLabel(item) else stringResource(event.type.labelRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                dateLabel(item.date, item.hebrew, mode),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            mitzvah?.let { m ->
                val shabbat = if (m.parsha != null) stringResource(R.string.mitzvah_shabbat, ParshaNames.label(m.parsha)) else stringResource(R.string.mitzvah_shabbat_holiday)
                Text(
                    stringResource(R.string.card_mitzvah_line, shabbat, gregorianShort(m.shabbat)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            NumberChip(item)
            if (greeted) Text(stringResource(R.string.card_greeted), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
        }
        CountdownPill(item.daysUntil)
    }
}

/**
 * The age / number of years as a chip of its own, so it is never cut off by a long name or date. A special number (a round age,
 * a named anniversary, a first yahrzeit) gets a coloured chip with its own wording instead.
 */
@Composable
internal fun NumberChip(item: UpcomingItem) {
    val number = item.number ?: return
    val special = milestoneLabel(item)
    val text = special ?: when (item.event.type) {
        EventType.BIRTHDAY -> stringResource(R.string.number_age, number)
        EventType.ANNIVERSARY -> stringResource(R.string.number_anniversary, number)
        EventType.YAHRZEIT -> if (number == 1) stringResource(R.string.number_yahrzeit_first) else stringResource(R.string.number_yahrzeit, number)
        else -> return
    }
    MilestoneBadge(text, major = item.milestone?.tier == Tier.MAJOR, special = special != null)
}

private const val HALF_LUMINANCE = 0.5f

@Composable
private fun MilestoneBadge(text: String, major: Boolean, special: Boolean = true) {
    val dark = MaterialTheme.colorScheme.background.luminance() < HALF_LUMINANCE
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (major) (if (dark) SpecialAmberDark else SpecialAmber) else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (major) OnSpecialAmber else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp).then(if (special) Modifier.clip(MaterialTheme.shapes.small).sheenOnce() else Modifier),
    ) {
        Text(
            (if (!special) "" else if (major) "🎉 " else "✨ ") + text,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun CountdownPill(days: Long) {
    val today = days == 0L
    Surface(
        modifier = if (today) Modifier.pulse() else Modifier,
        shape = MaterialTheme.shapes.large,
        color = if (today) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            countdownText(days),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (today) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun countdownText(days: Long): String = when (days) {
    0L -> stringResource(R.string.countdown_today)
    -1L -> stringResource(R.string.countdown_yesterday)
    in Long.MIN_VALUE..-2L -> stringResource(R.string.countdown_ago, -days)
    1L -> stringResource(R.string.countdown_tomorrow)
    2L -> stringResource(R.string.countdown_day_after)
    else -> stringResource(R.string.countdown_days, days)
}

/** "גיל 50" / "25 שנות נישואין" / "בר מצווה · שבת נח" — the second line of a card. */
@Composable
internal fun kindLabel(item: UpcomingItem): String {
    val event = item.event
    if (item.kind == ItemKind.MITZVAH) {
        val title = stringResource(if (event.gender == Gender.FEMALE) R.string.mitzvah_bat else R.string.mitzvah_bar)
        val parsha = item.mitzvah?.parsha
        val shabbat = if (parsha != null) stringResource(R.string.mitzvah_shabbat, ParshaNames.label(parsha)) else stringResource(R.string.mitzvah_shabbat_holiday)
        return "$title · $shabbat"
    }
    val number = item.number ?: return stringResource(event.type.labelRes())
    val count = when (event.type) {
        EventType.BIRTHDAY -> stringResource(R.string.number_age, number)
        EventType.ANNIVERSARY -> stringResource(R.string.number_anniversary, number)
        EventType.YAHRZEIT -> if (number == 1) stringResource(R.string.number_yahrzeit_first) else stringResource(R.string.number_yahrzeit, number)
        else -> null
    }
    return if (count == null) stringResource(event.type.labelRes()) else "${stringResource(event.type.labelRes())} · $count"
}

/** The highlight line for round birthdays, named anniversaries and yahrzeit milestones, or null. */
@Composable
internal fun milestoneLabel(item: UpcomingItem): String? {
    val m = item.milestone ?: return null
    m.gift?.let { return stringResource(R.string.milestone_anniversary_named, m.number, stringResource(it.labelRes())) }
    return when (item.event.type) {
        EventType.BIRTHDAY -> when (val special = m.specialAge) {
            SpecialAge.DECADE -> stringResource(R.string.age_decade, m.number)
            null -> null
            else -> stringResource(special.labelRes())
        }
        EventType.ANNIVERSARY -> stringResource(R.string.number_anniversary, m.number)
        EventType.YAHRZEIT -> if (m.number == 1) stringResource(R.string.number_yahrzeit_first) else stringResource(R.string.number_yahrzeit, m.number)
        else -> null
    }
}
