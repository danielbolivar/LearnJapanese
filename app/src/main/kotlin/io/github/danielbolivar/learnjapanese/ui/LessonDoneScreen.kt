package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.danielbolivar.learnjapanese.R

@Composable
fun LessonDoneScreen(state: Screen.LessonDone, onHome: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.lesson_done_title), style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.lesson_done_body, state.newWords), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(48.dp))
        Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(64.dp)) {
            Text(stringResource(R.string.action_back_home))
        }
    }
}
