package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.GrammarPoint

/** The title and the short explanation of a grammar note. */
internal fun GrammarPoint.texts(): Pair<Int, Int> = when (this) {
    GrammarPoint.WordOrder -> R.string.note_word_order_title to R.string.note_word_order_body
    GrammarPoint.Copula -> R.string.note_copula_title to R.string.note_copula_body
    GrammarPoint.TopicParticle -> R.string.note_topic_title to R.string.note_topic_body
    GrammarPoint.SubjectParticle -> R.string.note_subject_title to R.string.note_subject_body
    GrammarPoint.ObjectParticle -> R.string.note_object_title to R.string.note_object_body
    GrammarPoint.TargetParticle -> R.string.note_target_title to R.string.note_target_body
    GrammarPoint.PlaceParticle -> R.string.note_place_title to R.string.note_place_body
    GrammarPoint.PossessiveParticle -> R.string.note_possessive_title to R.string.note_possessive_body
    GrammarPoint.AlsoParticle -> R.string.note_also_title to R.string.note_also_body
    GrammarPoint.AndParticle -> R.string.note_and_title to R.string.note_and_body
    GrammarPoint.QuestionParticle -> R.string.note_question_title to R.string.note_question_body
    GrammarPoint.FromUntilParticles -> R.string.note_from_until_title to R.string.note_from_until_body
    GrammarPoint.DirectionParticle -> R.string.note_direction_title to R.string.note_direction_body
    GrammarPoint.SentenceEndParticles -> R.string.note_sentence_end_title to R.string.note_sentence_end_body
    GrammarPoint.Polite -> R.string.note_polite_title to R.string.note_polite_body
    GrammarPoint.Past -> R.string.note_past_title to R.string.note_past_body
    GrammarPoint.Negative -> R.string.note_negative_title to R.string.note_negative_body
    GrammarPoint.TeForm -> R.string.note_te_form_title to R.string.note_te_form_body
    GrammarPoint.Want -> R.string.note_want_title to R.string.note_want_body
    GrammarPoint.Ongoing -> R.string.note_ongoing_title to R.string.note_ongoing_body
    GrammarPoint.Request -> R.string.note_request_title to R.string.note_request_body
    GrammarPoint.Conditional -> R.string.note_conditional_title to R.string.note_conditional_body
    GrammarPoint.Try -> R.string.note_try_title to R.string.note_try_body
    GrammarPoint.Favor -> R.string.note_favor_title to R.string.note_favor_body
    GrammarPoint.Completion -> R.string.note_completion_title to R.string.note_completion_body
    GrammarPoint.InAdvance -> R.string.note_in_advance_title to R.string.note_in_advance_body
    GrammarPoint.LeftDone -> R.string.note_left_done_title to R.string.note_left_done_body
    GrammarPoint.TowardHere -> R.string.note_toward_here_title to R.string.note_toward_here_body
    GrammarPoint.OnwardFromHere -> R.string.note_onward_title to R.string.note_onward_body
    GrammarPoint.While -> R.string.note_while_title to R.string.note_while_body
    GrammarPoint.Listing -> R.string.note_listing_title to R.string.note_listing_body
    GrammarPoint.PassiveOrPotential -> R.string.note_passive_or_potential_title to R.string.note_passive_or_potential_body
    GrammarPoint.Causative -> R.string.note_causative_title to R.string.note_causative_body
    GrammarPoint.Hearsay -> R.string.note_hearsay_title to R.string.note_hearsay_body
    GrammarPoint.Should -> R.string.note_should_title to R.string.note_should_body
    GrammarPoint.Respectful -> R.string.note_respectful_title to R.string.note_respectful_body
}

/**
 * The grammar notes shown before a sentence that uses grammar the learner hasn't read about yet: one or two short
 * explanations, then the sentence plays (docs/research/grammar-notes.md).
 */
@Composable
fun GrammarNotes(points: List<GrammarPoint>, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.grammar_note_label).uppercase(),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = colors.onSurfaceVariant,
        )
        points.forEach { point ->
            val (title, body) = point.texts()
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainer, RoundedCornerShape(20.dp))
                    .padding(18.dp),
            ) {
                Text(stringResource(title), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                Text(stringResource(body), fontSize = 17.sp, lineHeight = 25.sp, color = colors.onSurface)
            }
        }
    }
}

/** In the dictionary sheet: the notes about a tapped word, closed until tapped, so a note can always be read again. */
@Composable
internal fun GrammarRows(points: List<GrammarPoint>) {
    if (points.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.dictionary_grammar), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.onSurfaceVariant)
        points.forEach { point ->
            var open by rememberSaveable(point) { mutableStateOf(false) }
            val (title, body) = point.texts()
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceContainer, RoundedCornerShape(16.dp))
                    .clickable { open = !open }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text((if (open) "▾ " else "▸ ") + stringResource(title), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                if (open) Text(stringResource(body), fontSize = 15.sp, lineHeight = 22.sp, color = colors.onSurface)
            }
        }
    }
}
