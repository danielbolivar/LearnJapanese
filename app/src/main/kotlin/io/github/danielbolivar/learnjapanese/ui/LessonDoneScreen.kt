package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.engine.Word

/** What this lesson brought: the new words, how many came back, and any word that is now known. */
@Composable
fun LessonDoneScreen(
    state: Screen.LessonDone,
    onKeepGoing: () -> Unit,
    onHome: () -> Unit,
    onCheckIn: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.lesson_done_title), fontSize = 30.sp, fontWeight = FontWeight.Bold)
            state.checkIn?.let { check ->
                Section(stringResource(R.string.check_in_result, check.right, check.total)) {
                    val before = state.previousCheckIn
                    Text(
                        if (before != null) {
                            stringResource(R.string.check_in_compare, (before.share * 100).toInt(), (check.share * 100).toInt())
                        } else {
                            stringResource(R.string.check_in_first)
                        },
                        fontSize = 16.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
            }

            if (state.newWords.isNotEmpty()) {
                Section(pluralStringResource(R.plurals.lesson_done_new_words, state.newWords.size, state.newWords.size)) {
                    WordChips(state.newWords)
                }
            }
            if (state.reviews > 0) {
                Text(
                    pluralStringResource(R.plurals.lesson_done_reviews, state.reviews, state.reviews),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant,
                )
            }
            val nowKnown = state.nowKnown.orEmpty()
            if (nowKnown.isNotEmpty()) {
                Section(pluralStringResource(R.plurals.lesson_done_now_known, nowKnown.size, nowKnown.size)) {
                    WordChips(nowKnown)
                }
            }
            state.today?.let { today -> StreakSummary(today, modifier = Modifier.padding(top = 8.dp)) }
            if (state.checkInDue) {
                Section(stringResource(R.string.check_in_offer_title)) {
                    Text(stringResource(R.string.check_in_offer_text), fontSize = 16.sp, color = colors.onSurfaceVariant)
                    OutlinedButton(onClick = onCheckIn, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text(stringResource(R.string.check_in_start), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            Button(
                onClick = onKeepGoing,
                colors = ButtonDefaults.buttonColors(containerColor = colors.onBackground, contentColor = colors.background),
                modifier = Modifier.fillMaxWidth().height(60.dp),
            ) {
                Text(stringResource(R.string.action_keep_going), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.action_back_home), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(24.dp)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        content()
    }
}

/** Each word with its reading above and meaning below, read out as "reading, meaning". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordChips(words: List<Word>) {
    val language = appLanguage()
    val colors = MaterialTheme.colorScheme
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        words.forEach { word ->
            val meaning = word.meanings[language].orEmpty()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clearAndSetSemantics { contentDescription = "${word.lemma}, ${word.reading}, $meaning" },
            ) {
                Text(word.reading, fontSize = 11.sp, color = colors.onSurfaceVariant)
                Text(word.lemma, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(meaning, fontSize = 13.sp, color = colors.onSurfaceVariant)
            }
        }
    }
}
