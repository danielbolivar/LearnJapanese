package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import io.github.danielbolivar.learnjapanese.engine.ConjugatedForm
import io.github.danielbolivar.learnjapanese.engine.Inflection
import io.github.danielbolivar.learnjapanese.engine.WordLookup
import io.github.danielbolivar.learnjapanese.engine.WordStatus

/**
 * The dictionary sheet for a tapped word: the conjugated word it is part of (if any), then the word, its
 * reading, whether the learner knows it, its meaning in the app language, and a button that says it alone.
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
            lookup.form?.let { ConjugatedFormCard(it) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.headword, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                    if (entry.reading != entry.headword) {
                        Text(entry.reading, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
                    }
                    lookup.readingHere?.let { here ->
                        Text(
                            stringResource(R.string.dictionary_read_here, here),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                        )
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

/** The word as it appears in the sentence (見ました), the dictionary form it comes from, and what each ending adds. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConjugatedFormCard(form: ConjugatedForm) {
    val colors = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Text(stringResource(R.string.dictionary_in_sentence), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
        Text(form.surface, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
        if (form.reading != form.surface) {
            Text(form.reading, fontSize = 17.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
        }
        (form.meanings[appLanguage()] ?: form.meanings["en"])?.let { meaning ->
            Text(
                stringResource(R.string.dictionary_means_here, meaning),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
        }
        Text(
            "${stringResource(R.string.dictionary_from)} ${form.dictionaryForm}",
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
        )
        if (form.inflections.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                form.inflections.forEach { inflection ->
                    Text(
                        stringResource(inflection.label()),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier
                            .background(colors.primaryContainer, RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

private fun Inflection.label(): Int = when (this) {
    Inflection.TeForm -> R.string.inflection_te_form
    Inflection.Past -> R.string.inflection_past
    Inflection.Polite -> R.string.inflection_polite
    Inflection.Negative -> R.string.inflection_negative
    Inflection.Want -> R.string.inflection_want
    Inflection.Ongoing -> R.string.inflection_ongoing
    Inflection.Request -> R.string.inflection_request
    Inflection.Try -> R.string.inflection_try
    Inflection.Favor -> R.string.inflection_favor
    Inflection.Completion -> R.string.inflection_completion
    Inflection.InAdvance -> R.string.inflection_in_advance
    Inflection.LeftDone -> R.string.inflection_left_done
    Inflection.TowardHere -> R.string.inflection_toward_here
    Inflection.OnwardFromHere -> R.string.inflection_onward_from_here
    Inflection.Conditional -> R.string.inflection_conditional
    Inflection.While -> R.string.inflection_while
    Inflection.Listing -> R.string.inflection_listing
    Inflection.PassiveOrPotential -> R.string.inflection_passive_or_potential
    Inflection.Causative -> R.string.inflection_causative
    Inflection.Hearsay -> R.string.inflection_hearsay
    Inflection.Should -> R.string.inflection_should
    Inflection.Respectful -> R.string.inflection_respectful
}
