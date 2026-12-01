package io.github.danielbolivar.learnjapanese.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.Exercise
import io.github.danielbolivar.learnjapanese.speech.Heard
import io.github.danielbolivar.learnjapanese.speech.JapaneseSpeech
import io.github.danielbolivar.learnjapanese.speech.SpeechAvailability

/**
 * Build it: the sentence's meaning, then the Japanese built from tiles. Tap a tile to add it, tap it in the
 * sentence to take it back. The sentence is not played first: hearing it would give the answer away.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BuildItBody(exercise: Exercise, onBuild: (List<String>) -> Unit) {
    val colors = MaterialTheme.colorScheme
    // Positions in exercise.tiles, so a tile that appears twice is still two tiles.
    val built = remember(exercise) { mutableStateListOf<Int>() }
    Text(stringResource(R.string.build_prompt).uppercase(), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = colors.onSurfaceVariant)
    Text(exercise.sentence.translations[appLanguage()].orEmpty(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
    val yourSentence = stringResource(R.string.build_your_sentence)
    Column(Modifier.fillMaxWidth().semantics { contentDescription = yourSentence }) {
        HorizontalDivider(thickness = 2.dp, color = colors.outlineVariant)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 132.dp).padding(vertical = 14.dp),
        ) {
            built.forEach { i ->
                Button(
                    onClick = { built.remove(i) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer),
                    modifier = Modifier.height(56.dp),
                ) { Text(exercise.tiles[i], fontSize = 24.sp, fontWeight = FontWeight.Bold) }
            }
        }
        HorizontalDivider(thickness = 2.dp, color = colors.outlineVariant)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        exercise.tiles.forEachIndexed { i, tile ->
            val used = i in built
            OutlinedButton(
                onClick = { built.add(i) },
                enabled = !used,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.height(56.dp),
            ) { Text(tile, fontSize = 24.sp, fontWeight = FontWeight.SemiBold) }
        }
    }
    Button(
        onClick = { onBuild(built.map { exercise.tiles[it] }) },
        enabled = built.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().height(64.dp),
    ) { Text(stringResource(R.string.action_check), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
}

/**
 * Say it: the sentence's meaning, then the learner says it in Japanese from memory. Recognized on the phone and
 * scored like Repeat. Without speech the lesson turns Say it into Build it ([onCantSpeak]).
 */
@Composable
internal fun SayItBody(
    exercise: Exercise,
    speech: JapaneseSpeech,
    availability: SpeechAvailability?,
    onSaid: (List<String>) -> Unit,
    onCantSpeak: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var listening by remember(exercise) { mutableStateOf(false) }
    var line by remember(exercise) { mutableStateOf<String?>(null) }
    DisposableEffect(exercise) { onDispose { speech.release() } }
    if (availability == SpeechAvailability.Unavailable || availability == SpeechAvailability.NeedsDownload) {
        // Nothing to listen with: build it instead, right away.
        LaunchedEffect(exercise) { onCantSpeak() }
        return
    }
    val failed = stringResource(R.string.repeat_failed)
    fun listen() {
        listening = true
        line = null
        speech.listen { heard ->
            when (heard) {
                Heard.Ready -> Unit
                is Heard.Partial -> line = heard.text
                is Heard.Failed -> { listening = false; line = failed }
                is Heard.Final -> { listening = false; onSaid(heard.alternatives) }
            }
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) listen() else onCantSpeak()
    }
    Text(stringResource(R.string.say_prompt).uppercase(), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp, color = colors.onSurfaceVariant)
    Text(exercise.sentence.translations[appLanguage()].orEmpty(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
    Text(stringResource(R.string.say_hint), fontSize = 15.sp, color = colors.onSurfaceVariant)
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        FilledIconButton(
            onClick = {
                when {
                    listening -> speech.stop()
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> listen()
                    else -> permission.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            enabled = availability == SpeechAvailability.Ready,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = if (listening) colors.primary else colors.primaryContainer,
                contentColor = if (listening) colors.onPrimary else colors.onPrimaryContainer,
            ),
            modifier = Modifier.size(104.dp),
        ) {
            Icon(
                MicIcon,
                contentDescription = stringResource(if (listening) R.string.action_stop_listening else R.string.action_speak),
                modifier = Modifier.size(44.dp),
            )
        }
        Text(
            line ?: stringResource(if (listening) R.string.repeat_listening else R.string.say_tap_mic),
            fontSize = 16.sp,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 14.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
