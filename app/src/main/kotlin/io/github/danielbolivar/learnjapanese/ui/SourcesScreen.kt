package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.data.ContentBundle
import io.github.danielbolivar.learnjapanese.data.Credit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val URL = Regex("""https?://[^\s,)]+""")

/**
 * Who made what the app contains, and under which license: the content bundle's credit table
 * (frequencies, sentences, JMdict, VOICEVOX and each voice) plus the app and its typeface.
 * A credit with a link opens it; JMdict's license (EDRDG) asks for that link to be shown.
 */
@Composable
fun SourcesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var credits by remember { mutableStateOf<List<Credit>>(emptyList()) }
    LaunchedEffect(Unit) { credits = withContext(Dispatchers.IO) { ContentBundle.credits(context) } }
    val fixed = listOf(
        Credit(stringResource(R.string.sources_app), "https://github.com/danielbolivar/LearnJapanese", "MIT"),
        Credit(stringResource(R.string.sources_font), "Colophon Foundry (https://github.com/googlefonts/dm-fonts)", "SIL OFL 1.1"),
    )

    Column(modifier = modifier.fillMaxSize().padding(horizontal = 22.dp).verticalScroll(rememberScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(R.string.sources_title), fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 4.dp))
        }
        Text(
            stringResource(R.string.sources_intro),
            fontSize = 15.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
        )
        SettingsGroup {
            (credits + fixed).forEach { CreditRow(it) }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun CreditRow(credit: Credit) {
    val uri = LocalUriHandler.current
    val link = URL.find(credit.credit)?.value
    SettingsRow(
        title = credit.subject,
        detail = "${credit.credit}\n${credit.license}",
        onClick = link?.let { { runCatching { uri.openUri(it) } } },
    ) {
        if (link != null) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
