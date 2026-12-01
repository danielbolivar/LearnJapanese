package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.DayState
import io.github.danielbolivar.learnjapanese.engine.Today

/**
 * The streak in a few words for Home's top row: how many days, and a mark that fills in once today is done.
 * Nothing while it loads.
 */
@Composable
fun StreakChip(today: Today?, modifier: Modifier = Modifier) {
    if (today == null) return
    val colors = MaterialTheme.colorScheme
    val label = if (today.streak == 0) {
        stringResource(R.string.streak_none)
    } else {
        pluralStringResource(R.plurals.streak_days, today.streak, today.streak)
    }
    val todayLabel = stringResource(if (today.doneToday) R.string.streak_today_done else R.string.streak_today_pending)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clearAndSetSemantics { contentDescription = "$label. $todayLabel" }
            .background(colors.surfaceContainer, RoundedCornerShape(50))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
    ) {
        Text(
            label,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (today.streak == 0) colors.onSurfaceVariant else colors.onSurface,
        )
        if (today.doneToday) {
            Box(Modifier.size(22.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(14.dp))
            }
        } else {
            // Today is still open: an empty ring, waiting to be filled.
            Box(Modifier.size(22.dp).border(2.dp, colors.outline, CircleShape))
        }
    }
}

/**
 * The streak line and the last four weeks as dots (oldest first, today last) for the end-of-lesson screen:
 * done, frozen and missed days, with a legend. Read out as one summary by screen readers.
 */
@Composable
fun StreakSummary(today: Today, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (today.streak == 0) {
                stringResource(R.string.streak_none)
            } else {
                pluralStringResource(R.plurals.streak_days, today.streak, today.streak)
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        if (today.frozenDates.isNotEmpty()) {
            Text(
                pluralStringResource(R.plurals.streak_frozen_kept, today.frozenDates.size, today.frozenDates.size),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
        }

        val days = today.recentDays
        val description = stringResource(
            R.string.streak_history_description,
            days.count { it.state == DayState.Done },
            days.count { it.state == DayState.Frozen },
            days.count { it.state == DayState.Missed },
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        ) {
            days.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    week.forEach { day -> DayDot(day.state, size = 16.dp) }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clearAndSetSemantics {},
        ) {
            LegendEntry(DayState.Done, stringResource(R.string.streak_legend_done))
            LegendEntry(DayState.Frozen, stringResource(R.string.streak_legend_frozen))
            LegendEntry(DayState.Missed, stringResource(R.string.streak_legend_missed))
        }
    }
}

@Composable
private fun LegendEntry(state: DayState, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DayDot(state, size = 12.dp)
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Done is solid, frozen is a soft fill, missed is a faint ring, today still open is a ring in the accent color. */
@Composable
private fun DayDot(state: DayState, size: Dp) {
    val colors = MaterialTheme.colorScheme
    val shape = CircleShape
    val dot = Modifier.size(size)
    Box(
        when (state) {
            DayState.Done -> dot.background(colors.primary, shape)
            DayState.Frozen -> dot.background(colors.primaryContainer, shape).border(1.dp, colors.primary.copy(alpha = 0.4f), shape)
            DayState.Missed -> dot.border(1.5.dp, colors.outlineVariant, shape)
            DayState.Pending -> dot.border(2.dp, colors.primary, shape)
            DayState.NotStarted -> dot.padding(size / 3).background(colors.surfaceVariant, shape)
        },
    )
}
