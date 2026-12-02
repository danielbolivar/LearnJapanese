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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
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
import io.github.danielbolivar.learnjapanese.engine.EpisodeQuestion
import io.github.danielbolivar.learnjapanese.handsfree.HandsFree
import io.github.danielbolivar.learnjapanese.engine.EpisodeStatus
import io.github.danielbolivar.learnjapanese.engine.Word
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
fun PodcastScreen(
    episodes: List<EpisodeStatus>?,
    onOpen: (Episode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onHandsFree: () -> Unit = {},
    handsFreeLoading: Boolean = false,
    onReading: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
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
            item(key = "hands-free") { HandsFreeCard(onHandsFree, handsFreeLoading) }
            item(key = "reading") { ReadingCard(onReading) }
            val (dialogues, stories) = episodes.partition { it.episode.dialogue }
            item(key = "stories") {
                Column(Modifier.padding(top = 18.dp, bottom = 2.dp)) {
                    Text(stringResource(R.string.podcast_stories), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.podcast_stories_detail), fontSize = 14.sp, color = colors.onSurfaceVariant)
                }
            }
            items(stories, key = { it.episode.id.value }) { status -> EpisodeRow(status, onOpen) }
            if (dialogues.isNotEmpty()) {
                item(key = "dialogues") {
                    Column(Modifier.padding(top = 18.dp, bottom = 2.dp)) {
                        Text(stringResource(R.string.dialogue_section), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.dialogue_section_detail), fontSize = 14.sp, color = colors.onSurfaceVariant)
                    }
                }
                items(dialogues, key = { it.episode.id.value }) { status -> EpisodeRow(status, onOpen) }
            }
        }
    }
}

/** An episode or mini dialogue on the list: open ones start on a tap, locked ones show how close they are. */
@Composable
private fun EpisodeRow(status: EpisodeStatus, onOpen: (Episode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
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
                    if (status.episode.dialogue) {
                        stringResource(R.string.dialogue_turns, status.episode.lines.count { it.speaker == Episode.LEARNER })
                    } else {
                        stringResource(R.string.podcast_minutes, status.episode.minutes())
                    }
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

/**
 * One episode playing: the transcript follows the line being said (furigana over kanji, the translation under
 * each line when asked for), a tap on a line jumps to it, and the controls sit at the bottom.
 */
@Composable
fun EpisodeScreen(
    episode: Episode,
    newWords: List<Word>,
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
    // Item 0 is the listening brief; lines follow it.
    LaunchedEffect(current) { if (current >= 0) list.animateScrollToItem(current + 1) }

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
            item { ListeningBrief(episode, newWords) }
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

/**
 * Before listening: the questions to listen for (prequestions: Pan & Carpenter 2023; a purpose for listening:
 * Vandergrift & Tafaghodtari 2010) and the few words in it the learner hasn't met yet.
 */
@Composable
private fun ListeningBrief(episode: Episode, newWords: List<Word>) {
    if (episode.questions.isEmpty() && newWords.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    Column(
        Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (episode.questions.isNotEmpty()) {
            Text(stringResource(R.string.podcast_listen_for), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.primary)
            episode.questions.forEach { Text("· " + it.question[language].orEmpty(), fontSize = 16.sp) }
        }
        if (newWords.isNotEmpty()) {
            Text(
                stringResource(R.string.podcast_new_words),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                modifier = Modifier.padding(top = if (episode.questions.isEmpty()) 0.dp else 8.dp),
            )
            newWords.forEach { word ->
                Text("${word.lemma}（${word.reading}）· ${word.meanings[language].orEmpty()}", fontSize = 15.sp)
            }
        }
    }
}

/**
 * After the episode: its questions, each answered once with the right answer shown, then listen again or finish.
 * It checks the gist only; it is not graded into word memory.
 */
@Composable
fun EpisodeQuizScreen(
    episode: Episode,
    onListenAgain: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    val shuffled = remember(episode.id) { episode.questions.map { q -> q to q.options.shuffled() } }
    val picked = remember(episode.id) { mutableStateListOf<Int?>().apply { repeat(shuffled.size) { add(null) } } }
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        PageHeader(episode.titles[language].orEmpty(), onDone)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(stringResource(R.string.podcast_quiz_title), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            shuffled.forEachIndexed { n, (question, options) ->
                QuizQuestion(question, options, picked[n], language) { picked[n] = it }
            }
            if (picked.all { it != null }) {
                val right = shuffled.indices.count { shuffled[it].second[picked[it]!!] == shuffled[it].first.right }
                Text(stringResource(R.string.podcast_quiz_score, right, shuffled.size), fontSize = 16.sp, color = colors.onSurfaceVariant)
            }
        }
        OutlinedButton(onClick = onListenAgain, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp)) {
            Text(stringResource(R.string.podcast_listen_again))
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp).height(56.dp)) {
            Text(stringResource(R.string.podcast_quiz_done))
        }
    }
}

@Composable
private fun QuizQuestion(
    question: EpisodeQuestion,
    options: List<Map<String, String>>,
    picked: Int?,
    language: String,
    onPick: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(question.question[language].orEmpty(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        options.forEachIndexed { i, option ->
            val isRight = option == question.right
            // Once answered, the right option is marked and a wrong pick is muted; mistakes are never red.
            val background = when {
                picked == null -> colors.surfaceContainer
                isRight -> colors.primaryContainer
                i == picked -> colors.surfaceContainerHighest
                else -> colors.surfaceContainer
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(background)
                    .clickable(enabled = picked == null, role = Role.Button) { onPick(i) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(option[language].orEmpty(), fontSize = 16.sp, modifier = Modifier.weight(1f))
                if (picked != null && isRight) {
                    Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.podcast_quiz_right_answer), tint = colors.primary)
                }
            }
        }
    }
}

/** Reading practice, for words already known by ear: kana first, kanji once a word is strong. */
@Composable
private fun ReadingCard(onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClick = onStart)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.reading_title), fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.reading_detail), fontSize = 14.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(12.dp))
        Box(Modifier.size(40.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.onPrimary)
        }
    }
}

/** Hands-free review, first on the page: audio only, for walks and commutes. */
@Composable
private fun HandsFreeCard(onStart: () -> Unit, loading: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.primaryContainer)
            .clickable(enabled = !loading, role = Role.Button, onClick = onStart)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.hands_free_title), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
            Text(
                stringResource(R.string.hands_free_detail),
                fontSize = 14.sp,
                color = colors.onPrimaryContainer,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        if (loading) {
            CircularProgressIndicator(Modifier.size(32.dp))
        } else {
            Box(Modifier.size(40.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.onPrimary)
            }
        }
    }
}

/**
 * Hands-free review playing: the sentence being said, big, its meaning once it has been said, and the controls.
 * The screen can be turned off; playback goes on.
 */
@Composable
fun HandsFreeScreen(
    episode: Episode,
    state: PodcastState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    val index = if (state.episode == episode.id) state.line.coerceIn(0, episode.lines.lastIndex) else 0
    // The sentence playing starts at the last first-Japanese line; its meaning shows once it has been said.
    val start = (index downTo 0).firstOrNull { episode.lines[it].speaker == HandsFree.FIRST } ?: 0
    val japanese = episode.lines.getOrNull(start)
    val meaningSaid = (start..index).any { episode.lines[it].speaker == HandsFree.MEANING || episode.lines[it].speaker == HandsFree.AGAIN }
    val sentence = episode.lines.take(start + 1).count { it.speaker == HandsFree.FIRST }
    val total = episode.lines.count { it.speaker == HandsFree.FIRST }
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        PageHeader(stringResource(R.string.hands_free_title), onBack)
        Text(
            stringResource(R.string.hands_free_how),
            fontSize = 15.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (japanese != null) {
                Furigana(japanese.tokens, highlight = { false }, fontSize = 28.sp)
                if (meaningSaid) {
                    Text(
                        japanese.translations[language].orEmpty(),
                        fontSize = 18.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            Text(stringResource(R.string.hands_free_progress, sentence, total), fontSize = 14.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 24.dp))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
        ) {
            val playing = state.playing && state.episode == episode.id
            val toggleLabel = stringResource(if (playing) R.string.podcast_pause else R.string.podcast_play)
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(72.dp).semantics { contentDescription = toggleLabel },
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
            ) {
                if (playing) {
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
