package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.PathStop
import kotlin.math.roundToInt

/** Coverage as a whole percentage; "<1" while it is above zero but still tiny. */
fun coverageText(coverage: Double): String {
    val percent = coverage * 100
    return when {
        percent > 0 && percent < 1 -> "<1"
        else -> percent.roundToInt().toString()
    }
}

/**
 * How much Japanese I understand, my streak history and the whole path. Any stop on the path can be
 * started with one tap; nothing is locked.
 */
@Composable
fun ProgressScreen(
    state: Screen.ProgressPage,
    onBack: () -> Unit,
    onStartStop: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.progress_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
        }

        val progress = state.progress
        val path = state.path
        if (progress == null || path == null) {
            Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            item {
                val percent = coverageText(progress.coverage)
                Column(
                    Modifier.fillMaxWidth().padding(top = 12.dp)
                        .background(colors.surfaceContainer, RoundedCornerShape(24.dp)).padding(20.dp),
                ) {
                    Text(
                        stringResource(R.string.progress_coverage_value, percent),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                    Text(stringResource(R.string.progress_coverage_label), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Stat(progress.knownWords, stringResource(R.string.progress_known_words))
                        Stat(progress.wordsHeard, stringResource(R.string.progress_words_heard))
                    }
                }
            }
            state.today?.let { today ->
                item {
                    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
                        SectionTitle(stringResource(R.string.progress_streak))
                        StreakSummary(today, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item { SectionTitle(stringResource(R.string.progress_path), Modifier.padding(top = 24.dp)) }
            path.blocks.forEach { block ->
                item(key = "block-${block.firstRank}") {
                    Text(
                        stringResource(R.string.progress_block, block.firstRank, block.lastRank),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                    )
                }
                items(block.stops, key = { "stop-${it.index}" }) { stop ->
                    StopRow(stop, current = stop.index == path.current, onClick = { onStartStop(stop.index) })
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun Stat(value: Int, label: String) {
    Column {
        Text(value.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(bottom = 10.dp),
    )
}

/** One stop: a marker on the line (done, here, ahead) and its words. Tapping starts that lesson. */
@Composable
private fun StopRow(stop: PathStop, current: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val words = stop.words.joinToString("・") { it.lemma }
    val status = stringResource(
        when {
            stop.done -> R.string.progress_stop_done
            current -> R.string.progress_stop_current
            else -> R.string.progress_stop_ahead
        },
    )
    val description = stringResource(R.string.progress_stop_description, stop.index + 1, status, words)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .background(if (current) colors.surfaceContainer else colors.background, RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
            when {
                stop.done -> Box(Modifier.size(24.dp).background(colors.onBackground, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.background, modifier = Modifier.size(14.dp))
                }
                current -> Box(
                    Modifier.size(28.dp).background(colors.primaryContainer, CircleShape).padding(5.dp).background(colors.primary, CircleShape),
                )
                else -> Box(Modifier.size(16.dp).border(3.dp, colors.outlineVariant, CircleShape))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                words,
                fontSize = 18.sp,
                fontWeight = if (current) FontWeight.Bold else FontWeight.Medium,
                color = if (stop.done || current) colors.onBackground else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!stop.done && stop.heard > 0) {
                Text(
                    stringResource(R.string.progress_stop_partial, stop.heard, stop.words.size),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
