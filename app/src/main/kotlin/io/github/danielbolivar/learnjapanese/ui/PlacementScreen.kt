package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R

/** First launch: a 2-minute listening test to start at the right place, or start from zero. */
@Composable
fun WelcomeScreen(onTakeTest: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 24.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)) {
            Text(stringResource(R.string.welcome_title), fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.welcome_body), fontSize = 18.sp, color = colors.onSurfaceVariant)
        }
        Button(
            onClick = onTakeTest,
            colors = ButtonDefaults.buttonColors(containerColor = colors.onBackground, contentColor = colors.background),
            modifier = Modifier.fillMaxWidth().height(64.dp),
        ) { Text(stringResource(R.string.welcome_take_test), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        OutlinedButton(onClick = onSkip, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).height(64.dp)) {
            Text(stringResource(R.string.welcome_from_zero), fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** One placement sentence: audio only. The learner says whether they understood it. */
@Composable
fun PlacementScreen(
    state: Screen.Placement,
    onReplay: () -> Unit,
    onAnswer: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.action_close_lesson))
            }
            Text(
                stringResource(R.string.placement_progress, state.number),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            Text(stringResource(R.string.placement_prompt), fontSize = 22.sp, fontWeight = FontWeight.Bold)
            FilledIconButton(
                onClick = onReplay,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.onBackground, contentColor = colors.background),
                modifier = Modifier.size(width = 64.dp, height = 56.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.action_replay), modifier = Modifier.size(28.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = { onAnswer(false) }, modifier = Modifier.weight(1f).height(64.dp)) {
                Text(stringResource(R.string.action_not_understood), fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            Button(onClick = { onAnswer(true) }, modifier = Modifier.weight(1f).height(64.dp)) {
                Text(stringResource(R.string.action_understood), fontSize = 17.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
        }
    }
}
