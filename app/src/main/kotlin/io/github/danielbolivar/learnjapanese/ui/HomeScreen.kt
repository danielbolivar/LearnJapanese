package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.danielbolivar.learnjapanese.R

/** One screen, one big button. */
@Composable
fun HomeScreen(
    state: Screen.Home,
    onContinue: () -> Unit,
    updateReady: Boolean = false,
    onUpdate: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.home_tagline),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(48.dp))
        if (state.allDone) {
            Text(
                text = stringResource(R.string.home_all_done),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
        } else if (state.loading) {
            CircularProgressIndicator()
        } else {
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(96.dp)) {
                Text(stringResource(R.string.action_continue), style = MaterialTheme.typography.headlineMedium)
            }
        }
        if (updateReady) {
            // Shown only when Android asks the learner to confirm an update.
            Spacer(Modifier.height(24.dp))
            OutlinedButton(onClick = onUpdate, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.action_update))
            }
        }
    }
}
