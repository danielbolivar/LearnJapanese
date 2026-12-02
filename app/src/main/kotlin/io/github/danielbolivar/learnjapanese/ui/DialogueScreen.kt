package io.github.danielbolivar.learnjapanese.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.Episode
import io.github.danielbolivar.learnjapanese.engine.EpisodeLine
import io.github.danielbolivar.learnjapanese.engine.RepeatScore
import io.github.danielbolivar.learnjapanese.speech.Heard
import io.github.danielbolivar.learnjapanese.speech.JapaneseSpeech
import io.github.danielbolivar.learnjapanese.speech.SpeechAvailability
import kotlinx.coroutines.launch

/**
 * A mini dialogue: the app says its lines; on the learner's turn they see what to say in their language, say it in
 * Japanese, and then hear and see how it is said. Speaking is practice, never a gate: "Show me" is always there.
 */
@Composable
fun DialogueScreen(
    dialogue: Episode,
    speech: JapaneseSpeech,
    /** Null while the phone is still being asked whether it can recognize Japanese. */
    availability: SpeechAvailability?,
    score: suspend (EpisodeLine, List<String>) -> RepeatScore,
    /** Plays a line's audio and calls back when it has been said. */
    play: (audio: String, onDone: () -> Unit) -> Unit,
    /** Called once, when the last line has been said. */
    onFinished: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val language = appLanguage()
    val lines = dialogue.lines
    // Run counts the times through, so "Again" starts every step over.
    var run by remember(dialogue.id) { mutableIntStateOf(0) }
    var step by remember(dialogue.id, run) { mutableIntStateOf(0) }
    var revealed by remember(dialogue.id, run, step) { mutableStateOf(false) }
    var attempt by remember(dialogue.id, run, step) { mutableStateOf<Attempt>(Attempt.None) }
    var finished by remember(dialogue.id) { mutableStateOf(false) }
    val done = step > lines.lastIndex
    val line = lines.getOrNull(step)
    val yourTurn = line?.speaker == Episode.LEARNER
    DisposableEffect(dialogue.id) { onDispose { speech.release() } }

    fun advance() {
        step += 1
    }
    LaunchedEffect(dialogue.id, run, step) {
        if (line == null) {
            if (!finished) {
                finished = true
                onFinished()
            }
        } else if (!yourTurn) {
            // The app's lines play and move on by themselves.
            play(line.audio) { advance() }
        }
    }
    fun reveal() {
        if (line == null) return
        revealed = true
        play(line.audio) {}
    }

    fun listen() {
        val said = line ?: return
        attempt = Attempt.Listening("")
        speech.listen { heard ->
            when (heard) {
                Heard.Ready -> Unit
                is Heard.Partial -> attempt = Attempt.Listening(heard.text)
                is Heard.Failed -> attempt = Attempt.Failed
                is Heard.Final -> scope.launch {
                    attempt = Attempt.Scored(score(said, heard.alternatives), heard.alternatives.firstOrNull().orEmpty())
                    // After the attempt, the model: how it is said.
                    reveal()
                }
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listen() else attempt = Attempt.NoPermission
    }
    fun onMic() {
        when {
            attempt is Attempt.Listening -> speech.stop()
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> listen()
            else -> permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val list = rememberLazyListState()
    LaunchedEffect(step) { list.animateScrollToItem(step.coerceAtMost(lines.lastIndex).coerceAtLeast(0)) }

    Column(modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(dialogue.titles[language].orEmpty(), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
        }
        Text(
            stringResource(R.string.dialogue_how),
            fontSize = 15.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
        )
        LazyColumn(state = list, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(lines.take(step + 1)) { index, said ->
                val mine = said.speaker == Episode.LEARNER
                val shown = !mine || index < step || revealed
                Column(
                    horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth(0.88f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (mine) colors.primaryContainer else colors.surfaceContainer)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        if (mine) {
                            Text(stringResource(R.string.dialogue_you), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = colors.primary)
                        }
                        if (shown) Furigana(said.tokens, highlight = { false }, fontSize = 22.sp)
                        Text(
                            said.translations[language].orEmpty(),
                            fontSize = if (shown) 15.sp else 19.sp,
                            fontWeight = if (shown) FontWeight.Normal else FontWeight.SemiBold,
                            color = if (shown) colors.onSurfaceVariant else colors.onSurface,
                        )
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when {
                done -> {
                    Text(stringResource(R.string.dialogue_done), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { run += 1 }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Text(stringResource(R.string.dialogue_again))
                    }
                    Button(onClick = onBack, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                        Text(stringResource(R.string.podcast_quiz_done))
                    }
                }
                yourTurn -> {
                    when (availability) {
                        SpeechAvailability.Ready -> Mic(attempt, onMic = ::onMic, tapHint = stringResource(R.string.dialogue_tap_mic))
                        SpeechAvailability.NeedsDownload -> Note(stringResource(R.string.repeat_downloading))
                        SpeechAvailability.Unavailable -> Note(stringResource(R.string.dialogue_no_speech))
                        null -> Unit
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = ::reveal,
                            enabled = attempt !is Attempt.Listening,
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) {
                            Text(stringResource(if (revealed) R.string.action_replay else R.string.dialogue_show))
                        }
                        if (revealed) {
                            Button(onClick = { speech.release(); advance() }, modifier = Modifier.weight(1f).height(56.dp)) {
                                Text(stringResource(R.string.action_next), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> Unit
            }
        }
    }
}
