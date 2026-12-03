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
 * The dictionary sheet for a tapped word. When the word is conjugated (見ました), the sheet leads with what the
 * learner heard and what it means in that sentence; the dictionary form it comes from (見る) follows, smaller.
 * A plain word shows the word, its reading, whether the learner knows it and its meaning.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DictionarySheet(
    lookup: WordLookup,
    onPlay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
        ) {
            val form = lookup.form
            if (form != null) {
                HeardForm(form)
                DictionaryForm(lookup, onPlay)
            } else {
                PlainWord(lookup, onPlay)
            }
            GrammarRows(lookup.grammar)
        }
    }
}

/** A word that is not conjugated: big, with its reading, status and meaning. */
@Composable
private fun PlainWord(lookup: WordLookup, onPlay: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val entry = lookup.entry
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(entry.headword, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
            if (entry.reading != entry.headword) {
                Text(entry.reading, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
            }
            lookup.readingHere?.let { here ->
                Text(stringResource(R.string.dictionary_read_here, here), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = colors.primary)
            }
        }
        entry.audio?.let { PlayButton(it, onPlay, 56) }
    }
    lookup.status?.let { StatusPill(it) }
    Text(
        entry.glosses[appLanguage()] ?: entry.glosses["en"].orEmpty(),
        fontSize = 20.sp,
        fontWeight = FontWeight.Medium,
        color = colors.onSurface,
    )
}

/** The dictionary form a conjugated word comes from, kept small under what the learner heard. */
@Composable
private fun DictionaryForm(lookup: WordLookup, onPlay: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val entry = lookup.entry
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHigh, RoundedCornerShape(20.dp))
            .padding(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // The verb or adjective the form comes from, even when an ending (まし) was tapped.
            val form = lookup.form
            val root = form?.dictionaryForm ?: entry.headword
            val rootReading = form?.dictionaryReading?.ifEmpty { null } ?: entry.reading
            val glosses = form?.dictionaryMeanings?.ifEmpty { null } ?: entry.glosses
            val reading = if (rootReading != root) " ($rootReading)" else ""
            Text(
                "${stringResource(R.string.dictionary_from)} $root$reading",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceVariant,
            )
            Text(
                glosses[appLanguage()] ?: glosses["en"].orEmpty(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant,
            )
            lookup.status?.let { StatusPill(it) }
        }
        entry.audio?.let { PlayButton(it, onPlay, 44) }
    }
}

@Composable
private fun PlayButton(audio: String, onPlay: (String) -> Unit, size: Int) {
    val colors = MaterialTheme.colorScheme
    FilledIconButton(
        onClick = { onPlay(audio) },
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
        modifier = Modifier.size(size.dp),
    ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.dictionary_play_word), modifier = Modifier.size((size / 2).dp))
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

/** What the learner heard (見ました), how it is read, what it means in this sentence and what each ending adds. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeardForm(form: ConjugatedForm) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.dictionary_in_sentence), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
        Text(form.surface, fontSize = 44.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
        if (form.reading != form.surface) {
            Text(form.reading, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = colors.onSurfaceVariant)
        }
        (form.meanings[appLanguage()] ?: form.meanings["en"])?.let { meaning ->
            Text(
                stringResource(R.string.dictionary_means_here, meaning),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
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

/** One sentence on what an ending changes in the word, for the short lesson on how a heard word is made. */
internal fun Inflection.explanation(): Int = when (this) {
    Inflection.TeForm -> R.string.explain_te_form
    Inflection.Past -> R.string.explain_past
    Inflection.Polite -> R.string.explain_polite
    Inflection.Negative -> R.string.explain_negative
    Inflection.Want -> R.string.explain_want
    Inflection.Ongoing -> R.string.explain_ongoing
    Inflection.Request -> R.string.explain_request
    Inflection.Try -> R.string.explain_try
    Inflection.Favor -> R.string.explain_favor
    Inflection.Completion -> R.string.explain_completion
    Inflection.InAdvance -> R.string.explain_in_advance
    Inflection.LeftDone -> R.string.explain_left_done
    Inflection.TowardHere -> R.string.explain_toward_here
    Inflection.OnwardFromHere -> R.string.explain_onward_from_here
    Inflection.Conditional -> R.string.explain_conditional
    Inflection.While -> R.string.explain_while
    Inflection.Listing -> R.string.explain_listing
    Inflection.PassiveOrPotential -> R.string.explain_passive_or_potential
    Inflection.Causative -> R.string.explain_causative
    Inflection.Hearsay -> R.string.explain_hearsay
    Inflection.Should -> R.string.explain_should
    Inflection.Respectful -> R.string.explain_respectful
}
