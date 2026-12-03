package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.TextButton
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.ConjugatedForm
import io.github.danielbolivar.learnjapanese.engine.Sentence
import io.github.danielbolivar.learnjapanese.engine.Exercise
import io.github.danielbolivar.learnjapanese.engine.ExerciseKind
import io.github.danielbolivar.learnjapanese.engine.Word
import io.github.danielbolivar.learnjapanese.speech.JapaneseSpeech
import io.github.danielbolivar.learnjapanese.speech.SpeechAvailability
import io.github.danielbolivar.learnjapanese.engine.ItemKind
import io.github.danielbolivar.learnjapanese.engine.LessonItem
import io.github.danielbolivar.learnjapanese.engine.Token

/** "en" when the app runs in English, otherwise "es" (Spanish is the default language). */
@Composable
fun appLanguage(): String =
    if (LocalConfiguration.current.locales[0].language == "en") "en" else "es"

@Composable
fun LessonScreen(
    state: Screen.Lesson,
    onReplay: () -> Unit,
    onSlow: () -> Unit,
    onPick: (Sentence?) -> Unit,
    onNext: () -> Unit,
    onPickWord: (Word?) -> Unit,
    onBuild: (List<String>) -> Unit,
    onSaid: (List<String>) -> Unit,
    onCantSpeak: () -> Unit,
    speech: JapaneseSpeech,
    speechAvailability: SpeechAvailability?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onLookUp: (List<Token>, Int) -> Unit = { _, _ -> },
    onNotesRead: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close_lesson))
            }
            Stations(
                count = state.items.size,
                current = state.index,
                description = stringResource(R.string.lesson_progress, state.index + 1, state.items.size),
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }

        // New grammar in this sentence: a short explanation first, then the sentence plays.
        if (state.noteOpen) {
            GrammarNotes(
                state.item.notes,
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            )
            Button(onClick = onNotesRead, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.grammar_note_got_it), fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            return@Column
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            if (state.item.exercise != null) {
                state.exercise?.let { exercise ->
                    when {
                        state.revealed && exercise.kind.productive ->
                            ProducedBody(exercise, state.right, state.heard, onReplay, onSlow, onLookUp)
                        exercise.kind == ExerciseKind.BuildIt -> BuildItBody(exercise, onBuild)
                        exercise.kind == ExerciseKind.SayIt -> SayItBody(exercise, speech, speechAvailability, onSaid, onCantSpeak)
                        else -> ExerciseBody(exercise, state.form, state.revealed, state.pickedWord, onReplay, onSlow, onPickWord, onLookUp)
                    }
                }
            } else if (state.revealed) {
                CheckFeedback(right = state.right, translation = state.item.sentence.translations[language].orEmpty())
                Revealed(state.item, state.form, onLookUp)
            } else {
                Text(stringResource(R.string.check_prompt), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            if (state.item.exercise == null) PlayRow(onReplay, onSlow)
            if (!state.revealed && state.item.exercise == null) {
                Text(stringResource(R.string.check_hint), fontSize = 15.sp, color = colors.onSurfaceVariant)
                state.check?.let { check ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        check.options.forEach { option ->
                            OutlinedButton(
                                onClick = { onPick(option) },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                            ) {
                                Text(
                                    option.translations[language].orEmpty(),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.revealed) {
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.action_keep_going), fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
        } else if (state.item.exercise == ExerciseKind.SayIt) {
            TextButton(onClick = onCantSpeak, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.action_cant_speak), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        } else if (state.item.exercise == ExerciseKind.BuildIt) {
            TextButton(onClick = { onBuild(emptyList()) }, enabled = state.exercise != null, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.action_dont_know), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            // Guessing is fine, but saying so is honest: it counts as not understood.
            val ready = if (state.item.exercise != null) state.exercise != null else state.check != null
            TextButton(onClick = { if (state.item.exercise != null) onPickWord(null) else onPick(null) }, enabled = ready, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(stringResource(R.string.action_dont_know), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * A Meaning pick or Fill the gap: hear the sentence, pick one of four words. Once answered, the right option is
 * marked, a wrong pick is shown calmly, and the whole sentence is revealed.
 */
@Composable
private fun ExerciseBody(
    exercise: Exercise,
    form: ConjugatedForm?,
    answered: Boolean,
    picked: Word?,
    onReplay: () -> Unit,
    onSlow: () -> Unit,
    onPickWord: (Word?) -> Unit,
    onLookUp: (List<Token>, Int) -> Unit,
) {
    val language = appLanguage()
    val colors = MaterialTheme.colorScheme
    val target = exercise.target
    if (answered) {
        val right = picked?.id == target.id
        CheckFeedback(
            right = right,
            translation = form?.let { heardAs(it, target, language) }
                ?: "${target.lemma} (${target.reading}) · ${target.meanings[language].orEmpty()}",
            wrongTitle = stringResource(R.string.exercise_wrong_title),
        )
        Furigana(exercise.sentence.tokens, highlight = { it.wordId == target.id }, onTap = { onLookUp(exercise.sentence.tokens, it) })
        PitchLine(exercise.sentence)
        Text(exercise.sentence.translations[language].orEmpty(), fontSize = 19.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
        form?.let { HowItIsMade(it, target) }
        PlayRow(onReplay, onSlow)
        return
    }
    when (exercise.kind) {
        ExerciseKind.FillGap -> {
            Text(stringResource(R.string.exercise_gap_prompt), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            PlayRow(onReplay, onSlow)
            Furigana(exercise.sentence.tokens, highlight = { false }, gap = exercise.gap)
        }
        else -> {
            PlayRow(onReplay, onSlow)
            Text(
                if (form != null) {
                    stringResource(R.string.exercise_meaning_prompt_form, form.reading, form.dictionaryReading.ifEmpty { target.reading })
                } else {
                    stringResource(R.string.exercise_meaning_prompt, target.reading)
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        exercise.options.forEach { option ->
            OutlinedButton(
                onClick = { onPickWord(option) },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
            ) {
                if (exercise.kind == ExerciseKind.FillGap) {
                    Text(
                        if (option.lemma != option.reading) "${option.lemma}（${option.reading}）" else option.lemma,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(option.meanings[language].orEmpty(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

/** After a Build it or Say it: how it went, then the sentence revealed and played. */
@Composable
private fun ProducedBody(
    exercise: Exercise,
    right: Boolean,
    heard: String?,
    onReplay: () -> Unit,
    onSlow: () -> Unit,
    onLookUp: (List<Token>, Int) -> Unit,
) {
    val language = appLanguage()
    val colors = MaterialTheme.colorScheme
    CheckFeedback(
        right = right,
        translation = exercise.sentence.japanese,
        wrongTitle = stringResource(R.string.build_wrong_title),
    )
    Furigana(exercise.sentence.tokens, highlight = { it.wordId == exercise.target.id }, onTap = { onLookUp(exercise.sentence.tokens, it) })
    PitchLine(exercise.sentence)
    Text(exercise.sentence.translations[language].orEmpty(), fontSize = 19.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
    if (heard != null) {
        Text(
            if (heard.isBlank()) stringResource(R.string.repeat_heard_nothing) else stringResource(R.string.repeat_heard, heard),
            fontSize = 15.sp,
            color = colors.onSurfaceVariant,
        )
    }
    PlayRow(onReplay, onSlow)
}

@Composable
private fun PlayRow(onReplay: () -> Unit, onSlow: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilledIconButton(
            onClick = onReplay,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
            modifier = Modifier.size(width = 64.dp, height = 56.dp),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.action_replay), modifier = Modifier.size(28.dp))
        }
        // Word group by word group, with pauses: helps hear where each word ends.
        OutlinedButton(onClick = onSlow, modifier = Modifier.height(56.dp)) {
            Text(stringResource(R.string.action_slow), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** How the meaning check went: calm either way, never a penalty. */
@Composable
private fun CheckFeedback(right: Boolean, translation: String, wrongTitle: String = stringResource(R.string.check_wrong_title)) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Icon(
            if (right) Icons.Filled.Check else Icons.Filled.Refresh,
            contentDescription = null,
            tint = if (right) colors.primary else colors.onSurfaceVariant,
        )
        Column {
            Text(
                if (right) stringResource(R.string.check_right_title) else wrongTitle,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                if (right) stringResource(R.string.check_right_body) else "$translation\n" + stringResource(R.string.check_wrong_body),
                fontSize = 15.sp,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

/** Lesson progress as stations on a line: done, here, still ahead. */
@Composable
internal fun Stations(count: Int, current: Int, description: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier.height(24.dp).semantics { contentDescription = description }) {
        if (count == 0) return@Canvas
        val y = size.height / 2
        val edge = 9.dp.toPx()
        val step = if (count > 1) (size.width - 2 * edge) / (count - 1) else 0f
        fun x(i: Int) = edge + i * step
        drawLine(colors.outlineVariant, Offset(x(0), y), Offset(x(count - 1), y), 4.dp.toPx())
        drawLine(colors.onBackground, Offset(x(0), y), Offset(x(current), y), 4.dp.toPx())
        for (i in 0 until count) {
            when {
                i < current -> drawCircle(colors.onBackground, 5.dp.toPx(), Offset(x(i), y))
                i == current -> {
                    drawCircle(colors.primaryContainer, 13.dp.toPx(), Offset(x(i), y))
                    drawCircle(colors.primary, 9.dp.toPx(), Offset(x(i), y))
                }
                else -> drawCircle(colors.outlineVariant, 5.dp.toPx(), Offset(x(i), y))
            }
        }
    }
}

@Composable
private fun Revealed(item: LessonItem, form: ConjugatedForm?, onLookUp: (List<Token>, Int) -> Unit) {
    val language = appLanguage()
    val colors = MaterialTheme.colorScheme
    Furigana(item.sentence.tokens, highlight = { it.wordId == item.word.id }, onTap = { onLookUp(item.sentence.tokens, it) })
    PitchLine(item.sentence)
    Text(
        item.sentence.translations[language].orEmpty(),
        fontSize = 19.sp,
        fontWeight = FontWeight.Medium,
        color = colors.onSurfaceVariant,
    )
    Text(stringResource(R.string.dictionary_hint), fontSize = 14.sp, color = colors.onSurfaceVariant)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        // What was heard (見ました), not the dictionary form, when the word is conjugated in this sentence.
        Text(form?.surface ?: item.word.lemma, fontSize = 36.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
        Column(Modifier.padding(start = 14.dp)) {
            Text(
                stringResource(if (item.kind == ItemKind.New) R.string.lesson_new_word else R.string.lesson_heard_before).uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = colors.onSurfaceVariant,
            )
            Text(
                form?.let { heardAs(it, item.word, language, withSurface = false) }
                    ?: "${item.word.reading} · ${item.word.meanings[language].orEmpty()}",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
    form?.let { HowItIsMade(it, item.word) }
}

/** "見ました (みました) · vi, miré": the conjugated word as heard and what it means there. */
private fun heardAs(form: ConjugatedForm, word: Word, language: String, withSurface: Boolean = true): String {
    val meaning = form.meanings[language] ?: form.meanings["en"] ?: word.meanings[language].orEmpty()
    return if (withSurface) "${form.surface} (${form.reading}) · $meaning" else "${form.reading} · $meaning"
}

/**
 * A short lesson on how the heard word is made: the dictionary form and what it means, then each ending and
 * what it changes (docs/research/conjugated-forms-and-readings.md: explicit instruction on inflections that
 * learners otherwise don't notice).
 */
@Composable
private fun HowItIsMade(form: ConjugatedForm, word: Word) {
    if (form.inflections.isEmpty()) return
    val language = appLanguage()
    val colors = MaterialTheme.colorScheme
    val rootMeaning = form.dictionaryMeanings[language] ?: form.dictionaryMeanings["en"] ?: word.meanings[language].orEmpty()
    val reading = form.dictionaryReading.takeIf { it.isNotEmpty() && it != form.dictionaryForm }?.let { " ($it)" }.orEmpty()
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp)).padding(16.dp),
    ) {
        Text(stringResource(R.string.form_lesson_title, form.surface), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
        Text(stringResource(R.string.form_lesson_intro), fontSize = 14.sp, color = colors.onSurfaceVariant)
        Text("${form.dictionaryForm}$reading · $rootMeaning", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
        form.inflections.forEach { inflection ->
            Text("＋ " + stringResource(inflection.explanation()), fontSize = 15.sp, color = colors.onSurface)
        }
        (form.meanings[language] ?: form.meanings["en"])?.let { meaning ->
            Text(stringResource(R.string.form_lesson_result, form.surface, meaning), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.primary)
        }
    }
}

/** Punctuation and symbols have nothing to look up. */
private fun Token.isWord() = surface.any { it.isLetterOrDigit() }

private fun Char.isKanji() = this in '一'..'鿿' || this in '㐀'..'䶿' || this == '々'

/**
 * Japanese text with the reading above every token that contains kanji; the new word is marked.
 * Tapping a word opens it in the dictionary.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Furigana(
    tokens: List<Token>,
    highlight: (Token) -> Boolean,
    onTap: (index: Int) -> Unit = {},
    gap: Int = -1,
    fontSize: TextUnit = 34.sp,
) {
    val colors = MaterialTheme.colorScheme
    val blank = stringResource(R.string.exercise_gap_blank)
    FlowRow(verticalArrangement = Arrangement.Bottom) {
        tokens.forEachIndexed { index, token ->
            if (index == gap) {
                Box(
                    Modifier.padding(horizontal = 4.dp).width(64.dp).height(48.dp)
                        .drawBehind { drawLine(colors.primary, Offset(0f, size.height), Offset(size.width, size.height), 4.dp.toPx()) }
                        .semantics { contentDescription = blank },
                )
                return@forEachIndexed
            }
            val highlighted = highlight(token)
            val shape = RoundedCornerShape(10.dp)
            val tappable = if (token.isWord()) Modifier.clip(shape).clickable { onTap(index) } else Modifier
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (highlighted) {
                    Modifier.background(colors.primaryContainer, shape).then(tappable).padding(horizontal = 5.dp)
                } else {
                    tappable.padding(horizontal = 1.dp)
                },
            ) {
                Text(
                    if (token.surface.any { it.isKanji() }) token.reading else " ",
                    fontSize = fontSize * 0.36f,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                    color = if (highlighted) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
                Text(
                    token.surface,
                    fontSize = fontSize,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                    color = if (highlighted) colors.onPrimaryContainer else colors.onBackground,
                )
            }
        }
    }
}
