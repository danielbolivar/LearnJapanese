package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.audio.AudioPacks
import io.github.danielbolivar.learnjapanese.engine.ItemKind
import io.github.danielbolivar.learnjapanese.engine.LessonItem

/** How a piece of the line looks: travelled (solid) or still ahead (dashed). */
private data class Rail(val color: Color, val dashed: Boolean = false)

/**
 * The course as a train line: words already heard behind, today's lesson as the current station,
 * what is still ahead below it. One obvious button.
 */
@Composable
fun HomeScreen(
    state: Screen.Home,
    onContinue: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenPodcast: () -> Unit = {},
    onReviewMistakes: () -> Unit = {},
    updateReady: Boolean = false,
    onUpdate: () -> Unit = {},
    audioDownload: AudioPacks.Progress? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        // Streak and settings share a slim top bar; the coverage gets the full width below it.
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            StreakChip(state.today)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onOpenPodcast) {
                Text(stringResource(R.string.home_podcast), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }
        Coverage(state, onOpenProgress, Modifier.fillMaxWidth().padding(top = 12.dp))

        val preview = state.preview
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 20.dp),
        ) {
            when {
                preview == null -> Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> Line(state, preview, onContinue, onReviewMistakes)
            }
        }

        if (audioDownload != null && audioDownload.total > 0) {
            // The audio of later lessons arrives once after installing; the first lessons already have theirs.
            val share = audioDownload.done.toFloat() / audioDownload.total
            Text(
                stringResource(R.string.home_audio_downloading, (share * 100).toInt()),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(progress = { share }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp))
        }
        if (updateReady) {
            // A newer version is downloaded and Android needs a tap to install it.
            OutlinedButton(onClick = onUpdate, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(56.dp)) {
                Text(stringResource(R.string.action_update))
            }
        }
    }
}

/** "You understand 34% of everyday Japanese": one tap opens progress and the path. */
@Composable
private fun Coverage(state: Screen.Home, onOpenProgress: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val progress = state.progress
    val percent = coverageText(progress?.coverage ?: 0.0)
    val description = stringResource(R.string.home_coverage_description, percent)
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = progress != null, role = Role.Button, onClick = onOpenProgress)
            .clearAndSetSemantics { contentDescription = description }
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.home_coverage, percent),
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(R.string.home_coverage_hint),
            fontSize = 15.sp,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun Line(state: Screen.Home, preview: List<LessonItem>, onContinue: () -> Unit, onReviewMistakes: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val heard = state.progress?.wordsHeard ?: 0
    val newWords = preview.filter { it.kind == ItemKind.New }.map { it.word }
    val reviews = preview.count { it.kind == ItemKind.Review }
    val ahead = (state.progress?.courseWords ?: 0) - heard - newWords.size
    val travelled = Rail(colors.onBackground)
    val current = Rail(colors.primary)
    val future = Rail(colors.outlineVariant, dashed = true)

    if (heard > 0) {
        Station(top = null, bottom = travelled, markerCenter = 26.dp, marker = {
            Box(Modifier.size(32.dp).background(colors.onBackground, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = colors.background, modifier = Modifier.size(18.dp))
            }
        }) {
            Text(
                pluralStringResource(R.plurals.home_words_heard_station, heard, heard),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.heightIn(min = 52.dp).padding(top = 15.dp),
            )
        }
    }

    Station(
        top = if (heard > 0) travelled else null,
        bottom = if (ahead > 0) current else null,
        markerCenter = 40.dp,
        marker = {
            Box(
                Modifier.size(44.dp).background(colors.primaryContainer, CircleShape).padding(6.dp)
                    .background(colors.primary, CircleShape),
            )
        },
    ) {
        Column(
            Modifier.padding(vertical = 8.dp).fillMaxWidth()
                .background(colors.surfaceContainer, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (preview.isEmpty()) {
                Text(stringResource(R.string.home_all_done), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            } else {
                Text(
                    if (newWords.isNotEmpty()) {
                        pluralStringResource(R.plurals.home_new_words, newWords.size, newWords.size)
                    } else {
                        pluralStringResource(R.plurals.home_reviews_only, reviews, reviews)
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (newWords.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        newWords.take(3).forEach { word ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(word.reading, fontSize = 11.sp, color = colors.onSurfaceVariant)
                                Text(word.lemma, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                val more = newWords.size - 3
                if (more > 0 || (newWords.isNotEmpty() && reviews > 0)) {
                    Text(
                        listOfNotNull(
                            if (more > 0) stringResource(R.string.home_more_words, more) else null,
                            if (newWords.isNotEmpty() && reviews > 0) pluralStringResource(R.plurals.home_plus_reviews, reviews, reviews) else null,
                        ).joinToString(" · "),
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.onBackground, contentColor = colors.background),
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_start), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (state.mistakes > 0) {
                // A quiet second door: practice what went wrong lately. Never a warning, never red.
                OutlinedButton(onClick = onReviewMistakes, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        pluralStringResource(R.plurals.home_review_mistakes, state.mistakes, state.mistakes),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (ahead > 0) {
        Station(top = future, bottom = future, markerCenter = 26.dp, marker = {
            Box(Modifier.size(18.dp).background(colors.background, CircleShape).border(4.dp, colors.outlineVariant, CircleShape))
        }) {
            Text(
                pluralStringResource(R.plurals.home_words_ahead, ahead, ahead),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.heightIn(min = 52.dp).padding(top = 15.dp),
            )
        }
        Station(top = future, bottom = null, markerCenter = 0.dp, marker = {}) { Spacer(Modifier.height(60.dp)) }
    }
}

/** One stop on the line: the rail is drawn above and below the marker, the content sits to its right. */
@Composable
private fun Station(
    top: Rail?,
    bottom: Rail?,
    markerCenter: Dp,
    marker: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(
            Modifier.width(44.dp).fillMaxHeight().drawBehind {
                val x = size.width / 2
                val center = markerCenter.toPx()
                val stroke = 6.dp.toPx()
                fun segment(rail: Rail, from: Float, to: Float) = drawLine(
                    rail.color, Offset(x, from), Offset(x, to), stroke,
                    pathEffect = if (rail.dashed) PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 8.dp.toPx())) else null,
                )
                top?.let { segment(it, 0f, center) }
                bottom?.let { segment(it, center, size.height) }
            },
        ) {
            Box(Modifier.align(Alignment.TopCenter).layoutCenteredAt(markerCenter)) { marker() }
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) { content() }
    }
}

/** Places the child so its vertical center sits [center] below the top of this box. */
private fun Modifier.layoutCenteredAt(center: Dp) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(placeable.width, placeable.height) {
        placeable.place(0, center.roundToPx() - placeable.height / 2)
    }
}
