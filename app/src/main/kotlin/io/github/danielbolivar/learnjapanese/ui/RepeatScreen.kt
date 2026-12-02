package io.github.danielbolivar.learnjapanese.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.RepeatScore
import io.github.danielbolivar.learnjapanese.engine.RepeatVerdict
import io.github.danielbolivar.learnjapanese.engine.Sentence
import io.github.danielbolivar.learnjapanese.speech.Heard
import io.github.danielbolivar.learnjapanese.speech.JapaneseSpeech
import io.github.danielbolivar.learnjapanese.speech.SpeechAvailability
import kotlinx.coroutines.launch

/** One Repeat attempt, as the screen shows it. */
internal sealed interface Attempt {
    data object None : Attempt
    data class Listening(val partial: String) : Attempt
    data class Scored(val score: RepeatScore, val heard: String) : Attempt
    data object Failed : Attempt
    data object NoPermission : Attempt
}

/**
 * Repeat: the end of a lesson. The learner hears a sentence again, says it out loud and sees how close it was.
 * Next is always there: speaking is practice, never a gate.
 */
@Composable
fun RepeatScreen(
    state: Screen.Repeat,
    speech: JapaneseSpeech,
    /** Null while the phone is still being asked whether it can recognize Japanese. */
    availability: SpeechAvailability?,
    score: suspend (Sentence, List<String>) -> RepeatScore,
    onPlay: () -> Unit,
    onNext: () -> Unit,
    onCantSpeak: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sentence = state.sentence
    var attempt by remember(sentence.id) { mutableStateOf<Attempt>(Attempt.None) }
    DisposableEffect(sentence.id) { onDispose { speech.release() } }

    fun listen() {
        attempt = Attempt.Listening("")
        speech.listen { heard ->
            when (heard) {
                Heard.Ready -> Unit
                is Heard.Partial -> attempt = Attempt.Listening(heard.text)
                is Heard.Failed -> attempt = Attempt.Failed
                is Heard.Final -> scope.launch {
                    attempt = Attempt.Scored(score(sentence, heard.alternatives), heard.alternatives.firstOrNull().orEmpty())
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
            // Asked only here, the first time the learner taps the mic, right under the line that says why.
            else -> permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val colors = MaterialTheme.colorScheme
    val canSpeak = availability == SpeechAvailability.Ready
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close_lesson))
            }
            Stations(
                count = state.sentences.size,
                current = state.index,
                description = stringResource(R.string.repeat_progress, state.index + 1, state.sentences.size),
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.repeat_title), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Furigana(sentence.tokens, highlight = { false })
            Text(
                sentence.translations[appLanguage()].orEmpty(),
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant,
            )
            FilledIconButton(
                onClick = onPlay,
                enabled = attempt !is Attempt.Listening,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
                modifier = Modifier.size(width = 64.dp, height = 56.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.action_replay), modifier = Modifier.size(28.dp))
            }

            when (availability) {
                null -> Unit
                SpeechAvailability.Ready -> Mic(attempt, onMic = ::onMic)
                SpeechAvailability.NeedsDownload -> Note(stringResource(R.string.repeat_downloading))
                SpeechAvailability.Unavailable -> Note(stringResource(R.string.repeat_unavailable))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (canSpeak) {
                TextButton(onClick = { speech.release(); onCantSpeak() }, modifier = Modifier.weight(1f).heightIn(min = 64.dp)) {
                    Text(stringResource(R.string.action_cant_speak), fontSize = 16.sp, textAlign = TextAlign.Center)
                }
            }
            val done = attempt is Attempt.Scored
            val next: () -> Unit = { speech.release(); if (canSpeak) onNext() else onCantSpeak() }
            if (done || !canSpeak) {
                Button(onClick = next, modifier = Modifier.weight(1f).height(64.dp)) {
                    Text(stringResource(R.string.action_next), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                OutlinedButton(onClick = next, modifier = Modifier.weight(1f).height(64.dp)) {
                    Text(stringResource(R.string.action_skip), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun Mic(attempt: Attempt, onMic: () -> Unit, tapHint: String = stringResource(R.string.repeat_tap_mic)) {
    val colors = MaterialTheme.colorScheme
    val listening = attempt is Attempt.Listening
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        FilledIconButton(
            onClick = onMic,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (listening) colors.primary else colors.primaryContainer,
                contentColor = if (listening) colors.onPrimary else colors.onPrimaryContainer,
            ),
            modifier = Modifier.size(96.dp),
        ) {
            Icon(
                MicIcon,
                contentDescription = stringResource(if (listening) R.string.action_stop_listening else R.string.action_speak),
                modifier = Modifier.size(44.dp),
            )
        }
        val (line, detail) = when (attempt) {
            Attempt.None -> tapHint to stringResource(R.string.repeat_privacy)
            is Attempt.Listening -> stringResource(R.string.repeat_listening) to attempt.partial
            is Attempt.Scored -> stringResource(attempt.score.verdict.label()) to
                if (attempt.heard.isBlank()) stringResource(R.string.repeat_heard_nothing) else stringResource(R.string.repeat_heard, attempt.heard)
            Attempt.Failed -> stringResource(R.string.repeat_failed) to ""
            Attempt.NoPermission -> stringResource(R.string.repeat_no_permission) to ""
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(line, fontSize = 20.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (detail.isNotEmpty()) {
                Text(detail, fontSize = 15.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
internal fun Note(text: String) {
    Box(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp)).padding(16.dp),
    ) {
        Text(text, fontSize = 16.sp)
    }
}

private fun RepeatVerdict.label(): Int = when (this) {
    RepeatVerdict.Good -> R.string.repeat_good
    RepeatVerdict.Close -> R.string.repeat_close
    RepeatVerdict.TryAgain -> R.string.repeat_try_again
}

/** Material "mic" icon (Apache 2.0), drawn here because the core icon set doesn't include it. */
internal val MicIcon: ImageVector by lazy {
    ImageVector.Builder(name = "Mic", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = addPathNodes(
                "M12,14c1.66,0 2.99,-1.34 2.99,-3L15,5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3z" +
                    "M17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11L5,11c0,3.41 2.72,6.23 6,6.72L11,21h2v-3.28c3.28,-0.48 6,-3.3 6,-6.72h-1.7z",
            ),
            fill = SolidColor(Color.Black),
        )
        .build()
}
