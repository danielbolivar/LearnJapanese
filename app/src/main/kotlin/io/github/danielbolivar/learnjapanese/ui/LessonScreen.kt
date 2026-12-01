package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.LessonItem
import io.github.danielbolivar.learnjapanese.engine.Token

/** "es" when the app runs in Spanish, otherwise "en". */
@Composable
fun appLanguage(): String =
    if (LocalConfiguration.current.locales[0].language == "es") "es" else "en"

@Composable
fun LessonScreen(
    state: Screen.Lesson,
    onReplay: () -> Unit,
    onSlow: () -> Unit,
    onReveal: () -> Unit,
    onAnswer: (Answer) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close_lesson))
            }
            val label = stringResource(R.string.lesson_progress, state.index + 1, state.items.size)
            LinearProgressIndicator(
                progress = { state.index.toFloat() / state.items.size },
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 12.dp))
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (state.revealed) {
                Revealed(state.item)
            } else {
                Text(
                    stringResource(R.string.lesson_listen_prompt),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(32.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FilledTonalIconButton(onClick = onReplay, modifier = Modifier.size(88.dp)) {
                    Icon(
                        Icons.Filled.PlayArrow,
                        contentDescription = stringResource(R.string.action_replay),
                        modifier = Modifier.size(48.dp),
                    )
                }
                // Word group by word group, with pauses: helps hear where each word ends.
                OutlinedButton(onClick = onSlow, modifier = Modifier.height(56.dp)) {
                    Text(stringResource(R.string.action_slow), style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        if (state.revealed) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { onAnswer(Answer.NotUnderstood) }, modifier = Modifier.weight(1f).height(64.dp)) {
                    Text(stringResource(R.string.action_not_understood), textAlign = TextAlign.Center)
                }
                Button(onClick = { onAnswer(Answer.Understood) }, modifier = Modifier.weight(1f).height(64.dp)) {
                    Text(stringResource(R.string.action_understood), textAlign = TextAlign.Center)
                }
            }
        } else {
            FilledTonalButton(onClick = onReveal, modifier = Modifier.fillMaxWidth().height(64.dp)) {
                Text(stringResource(R.string.action_reveal), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun Revealed(item: LessonItem) {
    val language = appLanguage()
    Furigana(item.sentence.tokens, highlight = { it.wordId == item.newWord.id })
    Spacer(Modifier.height(12.dp))
    Text(
        item.sentence.translations[language].orEmpty(),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(24.dp))
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.lesson_new_word), style = MaterialTheme.typography.labelLarge)
            Text(
                "${item.newWord.lemma}  ·  ${item.newWord.reading}",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(item.newWord.meanings[language].orEmpty(), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun Char.isKanji() = this in '一'..'鿿' || this in '㐀'..'䶿' || this == '々'

/** Japanese text with the reading above every token that contains kanji. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Furigana(tokens: List<Token>, highlight: (Token) -> Boolean) {
    FlowRow(horizontalArrangement = Arrangement.Center, verticalArrangement = Arrangement.Bottom) {
        tokens.forEach { token ->
            val highlighted = highlight(token)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (highlighted) {
                    Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp)
                } else {
                    Modifier.padding(horizontal = 1.dp)
                },
            ) {
                Text(
                    if (token.surface.any { it.isKanji() }) token.reading else " ",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    token.surface,
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
