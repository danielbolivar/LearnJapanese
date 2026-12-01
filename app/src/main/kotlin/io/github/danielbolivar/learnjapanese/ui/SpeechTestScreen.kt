package io.github.danielbolivar.learnjapanese.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.danielbolivar.learnjapanese.speech.SpeechProbe

/**
 * Hidden developer screen (long-press the Settings title): checks whether this phone can recognize
 * Japanese on the device. Not translated on purpose; it's a tool for the owner, not for learners.
 */
@Composable
fun SpeechTestScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val probe = remember { SpeechProbe(context) }
    DisposableEffect(probe) { onDispose { probe.release() } }
    LaunchedEffect(probe) {
        probe.describeDevice()
        probe.checkSupport()
    }
    var pending by remember { mutableStateOf<String?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val kind = pending
        pending = null
        if (granted && kind != null) probe.listen(kind) else probe.log += "Microphone permission denied"
    }
    fun listen(kind: String) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            probe.listen(kind)
        } else {
            pending = kind
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val listening by probe.listening
    val partial by probe.partial

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Text("Speech test", fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
        }
        Text(
            "Turn on airplane mode, then tap a button and say:",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 16.dp),
        )
        Text("これは私の本です", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { listen("on-device") }, enabled = !listening, modifier = Modifier.fillMaxWidth()) { Text("1 · On-device recognizer") }
            OutlinedButton(onClick = { listen("default") }, enabled = !listening, modifier = Modifier.fillMaxWidth()) { Text("2 · Default recognizer, offline preferred") }
            OutlinedButton(onClick = { listen("google") }, enabled = !listening, modifier = Modifier.fillMaxWidth()) { Text("3 · Google recognizer, offline preferred") }
            if (listening) OutlinedButton(onClick = probe::stop, modifier = Modifier.fillMaxWidth()) { Text("Stop") }
            OutlinedButton(onClick = probe::downloadJapanese, enabled = !listening, modifier = Modifier.fillMaxWidth()) { Text("Download Japanese for on-device") }
            OutlinedButton(onClick = { probe.log += "— checking again —"; probe.checkSupport() }, enabled = !listening, modifier = Modifier.fillMaxWidth()) { Text("Check languages again") }
            Button(onClick = { copy(context, probe.log.joinToString("\n")) }, modifier = Modifier.fillMaxWidth()) { Text("Copy report") }
        }
        if (partial.isNotEmpty()) {
            Text(partial, fontSize = 20.sp, modifier = Modifier.padding(top = 12.dp))
        }
        SelectionContainer {
            Text(
                probe.log.joinToString("\n"),
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 16.dp),
            )
        }
    }
}

private fun copy(context: Context, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java)
    clipboard.setPrimaryClip(ClipData.newPlainText("Speech test", text))
}
