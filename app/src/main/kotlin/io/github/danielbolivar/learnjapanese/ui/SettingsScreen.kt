package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.reminder.Reminder

/** Everything the learner can change, on one short page. Each change applies right away. */
@Composable
fun SettingsScreen(
    reminder: Reminder,
    onReminderChange: (Reminder) -> Unit,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onOpenColors: () -> Unit,
    progress: @Composable () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSpeechTest: () -> Unit = {},
    onOpenSources: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                stringResource(R.string.settings_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                // Long-pressing the title opens the hidden speech test (developer diagnostic for M5).
                modifier = Modifier.padding(start = 4.dp).combinedClickable(onClick = {}, onLongClick = onOpenSpeechTest),
            )
        }

        ReminderSection(reminder, onReminderChange)

        if (AppLanguage.supported) {
            SectionLabel(R.string.settings_language)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                // Language names are written in their own language, so anyone can find theirs.
                val options = listOf(
                    AppLanguage.System to stringResource(R.string.language_system),
                    AppLanguage.Spanish to "Español",
                    AppLanguage.English to "English",
                )
                options.forEachIndexed { i, (option, label) ->
                    SegmentedButton(
                        selected = language == option,
                        onClick = { onLanguageChange(option) },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        modifier = Modifier.height(52.dp),
                    ) { Text(label) }
                }
            }
        }

        SectionLabel(R.string.settings_appearance)
        SettingsRow(title = stringResource(R.string.colors_title), onClick = onOpenColors) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }

        progress()

        SectionLabel(R.string.settings_about)
        SettingsRow(title = stringResource(R.string.sources_title), onClick = onOpenSources) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
internal fun SectionLabel(text: Int) {
    Text(
        stringResource(text),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 28.dp, bottom = 10.dp),
    )
}

/** One tappable line of settings: a title, an optional detail under it, and something at the end. */
@Composable
internal fun SettingsRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            if (detail != null) {
                Text(detail, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
        }
        trailing()
    }
}

/** Rows in one section, close together. */
@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}
