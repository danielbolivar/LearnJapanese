package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.Sentence

/**
 * The pitch line, after the reveal: the sentence in kana, as said, with a thin line above each mora that sits high
 * or drops low and steps where the pitch changes (Hirata 2004b). Accent phrases are spaced apart. Nothing shows for
 * bundles without pitch.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PitchLine(sentence: Sentence) {
    val phrases = remember(sentence.id, sentence.pitch) { sentence.pitchPhrases() }
    if (phrases.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val line = colors.primary
    val description = stringResource(R.string.pitch_description)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        phrases.forEach { phrase ->
            Row {
                phrase.forEachIndexed { i, mora ->
                    val stepFrom = phrase.getOrNull(i - 1)?.high
                    Text(
                        mora.kana,
                        fontSize = 15.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .drawBehind {
                                val stroke = 2.dp.toPx()
                                val highY = -6.dp.toPx()
                                val lowY = -1.dp.toPx()
                                val y = if (mora.high) highY else lowY
                                drawLine(line, Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
                                if (stepFrom != null && stepFrom != mora.high) {
                                    drawLine(line, Offset(0f, highY), Offset(0f, lowY), stroke, StrokeCap.Round)
                                }
                            },
                    )
                }
            }
        }
    }
}
