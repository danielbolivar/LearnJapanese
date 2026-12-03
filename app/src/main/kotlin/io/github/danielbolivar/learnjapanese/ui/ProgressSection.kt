package io.github.danielbolivar.learnjapanese.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import io.github.danielbolivar.learnjapanese.engine.ProgressData
import io.github.danielbolivar.learnjapanese.engine.InvalidProgressFile
import io.github.danielbolivar.learnjapanese.engine.ProgressFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Export the learner's progress to a file and import it back, through the phone's own file picker.
 * Importing checks the whole file first and replaces progress only after the learner confirms.
 */
@Composable
internal fun ProgressSection(store: DeviceLearnerStore, onImported: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<Int?>(null) }
    var pending by remember { mutableStateOf<ProgressData?>(null) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            status = withContext(Dispatchers.IO) {
                runCatching {
                    val text = ProgressFile.encode(ProgressData(store.answers(), store.finishedLessons(), store.exerciseResults(), store.listeningChecks(), store.grammarNotesRead()))
                    context.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(text.toByteArray()) }
                }.fold(onSuccess = { R.string.progress_exported }, onFailure = { R.string.progress_export_failed })
            }
        }
    }

    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val read = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                    // A progress file is small; anything huge isn't one.
                    if (bytes.size > MAX_FILE_BYTES) throw InvalidProgressFile("too large")
                    ProgressFile.decode(bytes.decodeToString())
                }
            }
            read.fold(
                onSuccess = { status = null; pending = it },
                onFailure = { status = if ((it as? InvalidProgressFile)?.newerVersion == true) R.string.progress_import_newer else R.string.progress_import_invalid },
            )
        }
    }

    SectionLabel(R.string.settings_progress)
    SettingsGroup {
        SettingsRow(
            title = stringResource(R.string.progress_export),
            detail = stringResource(R.string.progress_export_detail),
            onClick = { export.launch("learnjapanese-progress-${LocalDate.now()}.txt") },
        )
        SettingsRow(
            title = stringResource(R.string.progress_import),
            detail = stringResource(R.string.progress_import_detail),
            onClick = { import.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
        )
    }
    Text(
        stringResource(status ?: R.string.progress_auto_backup),
        fontSize = 14.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp, end = 4.dp),
    )

    pending?.let { data ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.progress_import_confirm_title)) },
            text = { Text(pluralStringResource(R.plurals.progress_import_confirm_body, data.answers.size, data.answers.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch {
                        status = withContext(Dispatchers.IO) {
                            runCatching { store.replaceAll(data) }
                                .fold(onSuccess = { R.string.progress_imported }, onFailure = { R.string.progress_import_failed })
                        }
                        if (status == R.string.progress_imported) onImported()
                    }
                }) { Text(stringResource(R.string.progress_import_replace)) }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }
}

private const val MAX_FILE_BYTES = 20 * 1024 * 1024
