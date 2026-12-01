package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.Episode
import io.github.danielbolivar.learnjapanese.engine.EpisodeStatus
import io.github.danielbolivar.learnjapanese.podcast.PodcastState
import kotlin.math.roundToInt

/** About how long an episode lasts: learner pace is about 7 characters a second, plus a pause per line. */
private fun Episode.minutes(): Int = ((lines.sumOf { it.japanese.length } / 7.0 + lines.size * 0.8) / 60).roundToInt().coerceAtLeast(1)

@Composable
private fun PageHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
        }
        Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
    }
}

/**
 * The episodes, easiest first. An open one plays on a tap; a locked one says how many of its words the learner
 * has met so far, since it opens at 95%.
 */
@Composable
fun PodcastScreen(episodes: List<EpisodeStatus>?, onOpen: (Episode) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        PageHeader(stringResource(R.string.podcast_title), onBack)
        Text(
            stringResource(R.string.podcast_intro),
            fontSize = 15.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 16.dp),
        )
        if (episodes == null) {
            Box(Modifier.fillMaxWidth().padding(top = 60.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Column
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 32.dp)) {
            itemsIndexed(episodes, key = { _, it -> it.episode.id.value }) { _, status ->
                val open = status.unlocked
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceContainer)
                        .clickable(enabled = open, role = Role.Button) { onOpen(status.episode) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            status.episode.titles[language].orEmpty(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (open) colors.onSurface else colors.onSurfaceVariant,
                        )
                        Text(
                            if (open) {
                                stringResource(R.string.podcast_minutes, status.episode.minutes())
                            } else {
                                stringResource(R.string.podcast_locked, (status.coverage * 100).toInt())
                            },
                            fontSize = 14.sp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        if (!open) {
                            LinearProgressIndicator(
                                progress = { (status.coverage / EpisodeStatus.UNLOCK_COVERAGE).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    if (open) {
                        Box(Modifier.size(40.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.onPrimary)
                        }
                    } else {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/**
 * One episode playing: the transcript follows the line being said (furigana over kanji, the translation under
 * each line when asked for), a tap on a line jumps to it, and the controls sit at the bottom.
 */
@Composable
fun EpisodeScreen(
    episode: Episode,
    state: PodcastState,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onLine: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    var translated by rememberSaveable { mutableStateOf(false) }
    val current = if (state.episode == episode.id) state.line else -1
    val list = rememberLazyListState()
    LaunchedEffect(current) { if (current >= 0) list.animateScrollToItem(current) }

    Column(modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        PageHeader(episode.titles[language].orEmpty(), onBack)
        Row(Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp)) {
            FilterChip(
                selected = translated,
                onClick = { translated = !translated },
                label = { Text(stringResource(R.string.podcast_translation)) },
            )
        }
        LazyColumn(state = list, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(episode.lines) { index, line ->
                val now = index == current
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (now) colors.primaryContainer.copy(alpha = 0.5f) else colors.background)
                        .clickable(role = Role.Button) { onLine(index) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    if (line.speaker != "N") {
                        Text(line.speaker, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                    }
                    Furigana(line.tokens, highlight = { false }, fontSize = 22.sp)
                    if (translated) {
                        Text(line.translations[language].orEmpty(), fontSize = 15.sp, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(R.string.podcast_previous), modifier = Modifier.size(36.dp))
            }
            val playing = state.playing && state.episode == episode.id
            val toggleLabel = stringResource(if (playing) R.string.podcast_pause else R.string.podcast_play)
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(72.dp).semantics { contentDescription = toggleLabel },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
            ) {
                if (playing) {
                    // Pause: two bars (the core icon set has no pause icon).
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(2) { Box(Modifier.width(7.dp).height(24.dp).background(colors.background, RoundedCornerShape(2.dp))) }
                    }
                } else {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(40.dp))
                }
            }
            IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(R.string.podcast_next), modifier = Modifier.size(36.dp))
            }
        }
    }
}
