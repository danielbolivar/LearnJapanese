package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R

/** Pick any color, and light, dark or the phone's setting. Changes apply right away. */
@Composable
fun ColorsScreen(
    choice: ThemeChoice,
    onChange: (ThemeChoice) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenSpeechTest: () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val dark = choice.isDark()
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(
                stringResource(R.string.colors_title),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                // Long-pressing the title opens the hidden speech test (developer diagnostic for M5).
                modifier = Modifier.padding(start = 4.dp).combinedClickable(onClick = {}, onLongClick = onOpenSpeechTest),
            )
        }

        Text(
            stringResource(R.string.colors_mode),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 24.dp, bottom = 10.dp),
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            val modes = listOf(ThemeMode.System to R.string.mode_system, ThemeMode.Light to R.string.mode_light, ThemeMode.Dark to R.string.mode_dark)
            modes.forEachIndexed { i, (mode, label) ->
                SegmentedButton(
                    selected = choice.mode == mode,
                    onClick = { onChange(choice.copy(mode = mode)) },
                    shape = SegmentedButtonDefaults.itemShape(i, modes.size),
                    modifier = Modifier.height(52.dp),
                ) { Text(stringResource(label)) }
            }
        }

        Text(
            stringResource(R.string.colors_palette),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = 28.dp, bottom = 10.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 24.dp)) {
            AppPalette.entries.forEach { palette ->
                val selected = choice.palette == palette
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainer, RoundedCornerShape(20.dp))
                        .then(if (selected) Modifier.border(2.dp, colors.onBackground, RoundedCornerShape(20.dp)) else Modifier)
                        .selectable(selected = selected, role = Role.RadioButton) { onChange(choice.copy(palette = palette)) }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(Modifier.size(36.dp).background(palette.swatch(dark), CircleShape), contentAlignment = Alignment.Center) {
                        if (selected) Icon(Icons.Filled.Check, contentDescription = null, tint = colorScheme(palette, dark).onPrimary, modifier = Modifier.size(20.dp))
                    }
                    Text(stringResource(palette.label()), fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 14.dp))
                }
            }
        }
    }
}

private fun AppPalette.label(): Int = when (this) {
    AppPalette.Indigo -> R.string.palette_indigo
    AppPalette.Matcha -> R.string.palette_matcha
    AppPalette.Sakura -> R.string.palette_sakura
    AppPalette.Gold -> R.string.palette_gold
    AppPalette.Violet -> R.string.palette_violet
}
