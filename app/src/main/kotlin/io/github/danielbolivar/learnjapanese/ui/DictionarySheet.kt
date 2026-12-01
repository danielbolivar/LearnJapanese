package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.WordLookup
import io.github.danielbolivar.learnjapanese.engine.WordStatus

/**
 * The dictionary sheet for a tapped word: the word, its reading, whether the learner knows it,
 * its meaning in the app language, and a button that says the word on its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionarySheet(
    lookup: WordLookup,
    onPlay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val entry = lookup.entry
    val language = appLanguage()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.headword, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    if (entry.reading != entry.headword) {
                        Text(entry.reading, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
                    }
                }
                entry.audio?.let { audio ->
                    FilledIconButton(
                        onClick = { onPlay(audio) },
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.dictionary_play_word), modifier = Modifier.size(28.dp))
                    }
                }
            }
            lookup.status?.let { StatusPill(it) }
            Text(
                entry.glosses[language] ?: entry.glosses["en"].orEmpty(),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
            )
        }
    }
}

@Composable
private fun StatusPill(status: WordStatus) {
    val colors = MaterialTheme.colorScheme
    val known = status == WordStatus.Known
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(if (known) colors.primaryContainer else colors.surfaceContainerHigh, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (known) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            stringResource(
                when (status) {
                    WordStatus.New -> R.string.dictionary_status_new
                    WordStatus.Heard -> R.string.dictionary_status_heard
                    WordStatus.Known -> R.string.dictionary_status_known
                },
            ),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (known) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}
