package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.ReadingItem
import io.github.danielbolivar.learnjapanese.engine.ReadingScript

/**
 * Reading practice: a word the learner knows by ear, written (kana, or kanji once the word is strong). They pick
 * what it means or how it is read; then they hear it with its reading and meaning. Not graded into word memory.
 */
@Composable
fun ReadingScreen(
    items: List<ReadingItem>,
    onPlay: (audio: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    var index by remember(items) { mutableIntStateOf(0) }
    var right by remember(items) { mutableIntStateOf(0) }
    var picked by remember(items, index) { mutableStateOf<String?>(null) }
    val item = items.getOrNull(index)

    Column(modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.reading_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
        }
        if (item == null) {
            Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                Text(stringResource(R.string.reading_done, right, items.size), fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).height(56.dp)) {
                Text(stringResource(R.string.podcast_quiz_done))
            }
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.reading_progress, index + 1, items.size),
                fontSize = 14.sp,
                color = colors.onSurfaceVariant,
            )
            Text(
                stringResource(if (item.script == ReadingScript.Kana) R.string.reading_what_means else R.string.reading_how_read),
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                item.written,
                fontSize = 52.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            item.options.forEach { option ->
                val isRight = option == item.answer
                val background = when {
                    picked == null -> colors.surfaceContainer
                    isRight -> colors.primaryContainer
                    option == picked -> colors.surfaceContainerHighest
                    else -> colors.surfaceContainer
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(background)
                        .clickable(enabled = picked == null, role = Role.Button) {
                            picked = option
                            if (isRight) right += 1
                            item.audio?.let(onPlay)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(option, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    if (picked != null && isRight) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.podcast_quiz_right_answer), tint = colors.primary)
                    }
                }
            }
            if (picked != null) {
                // The whole word once answered: how it is read and what it means.
                Text(
                    "${item.written}（${item.reading}）· ${item.meanings[language].orEmpty()}",
                    fontSize = 17.sp,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
        if (picked != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)) {
                item.audio?.let { audio ->
                    androidx.compose.material3.OutlinedButton(onClick = { onPlay(audio) }, modifier = Modifier.weight(1f).height(56.dp)) {
                        Text(stringResource(R.string.action_replay))
                    }
                }
                Button(onClick = { index += 1 }, modifier = Modifier.weight(1f).height(56.dp)) {
                    Text(stringResource(R.string.action_next), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
