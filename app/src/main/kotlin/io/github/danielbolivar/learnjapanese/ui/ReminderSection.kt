package io.github.danielbolivar.learnjapanese.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import io.github.danielbolivar.learnjapanese.R
import io.github.danielbolivar.learnjapanese.reminder.Anchor
import io.github.danielbolivar.learnjapanese.reminder.EveningReview
import io.github.danielbolivar.learnjapanese.reminder.Reminder
import io.github.danielbolivar.learnjapanese.reminder.label
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Daily reminder on/off, the moment of the day it is tied to, and its time. Turning it on asks for the notification
 * permission first, then for the moment ("after breakfast"): a plan tied to an existing routine (Gollwitzer &
 * Sheeran 2006).
 */
@Composable
internal fun ReminderSection(reminder: Reminder, onChange: (Reminder) -> Unit) {
    val context = LocalContext.current
    val current by rememberUpdatedState(reminder)
    var denied by remember { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var anchoring by rememberSaveable { mutableStateOf(false) }
    var evening by remember { mutableStateOf(EveningReview.isOn(context)) }
    val eveningPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            EveningReview.set(context, true)
            evening = true
        }
    }

    fun setEvening(on: Boolean) {
        val needsPermission = on && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            eveningPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            EveningReview.set(context, on)
            evening = on
        }
    }

    fun turnOn() {
        onChange(current.copy(enabled = true))
        if (current.anchor == null) anchoring = true
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) turnOn()
    }

    fun setEnabled(on: Boolean) {
        if (!on) {
            onChange(current.copy(enabled = false))
            return
        }
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            denied = false
            turnOn()
        }
    }

    SectionLabel(R.string.settings_reminder)
    SettingsGroup {
        SettingsRow(
            title = stringResource(R.string.reminder_switch),
            detail = stringResource(if (denied) R.string.reminder_permission_denied else R.string.reminder_detail),
            onClick = {
                if (denied) {
                    // Android won't ask again once refused; its own screen is the only way back.
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                    )
                } else {
                    setEnabled(!reminder.enabled)
                }
            },
        ) {
            Switch(checked = reminder.enabled, onCheckedChange = ::setEnabled, modifier = Modifier.padding(start = 12.dp))
        }
        if (reminder.enabled) {
            SettingsRow(
                title = stringResource(R.string.reminder_anchor),
                detail = stringResource(reminder.anchor?.label ?: R.string.reminder_anchor_none),
                onClick = { anchoring = true },
            )
            SettingsRow(title = stringResource(R.string.reminder_time), onClick = { picking = true }) {
                Text(formatTime(reminder.time), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            }
        }
        SettingsRow(
            title = stringResource(R.string.evening_switch),
            detail = stringResource(R.string.evening_detail, formatTime(EveningReview.TIME)),
            onClick = { setEvening(!evening) },
        ) {
            Switch(checked = evening, onCheckedChange = ::setEvening, modifier = Modifier.padding(start = 12.dp))
        }
    }

    if (anchoring) {
        AnchorDialog(
            current = reminder.anchor,
            onDismiss = { anchoring = false },
            onPick = {
                anchoring = false
                // The moment comes with a fitting time; the learner can still change the time after.
                onChange(current.copy(anchor = it, time = it.time))
            },
        )
    }

    if (picking) {
        TimeDialog(
            initial = reminder.time,
            onDismiss = { picking = false },
            onPick = {
                picking = false
                onChange(current.copy(time = it))
            },
        )
    }
}

@Composable
private fun formatTime(time: LocalTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeDialog(initial: LocalTime, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initial.hour,
        initialMinute = initial.minute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(24.dp)) {
                Text(stringResource(R.string.reminder_time), fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 20.dp))
                TimePicker(state = state)
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                    TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)) }) { Text(stringResource(R.string.action_ok)) }
                }
            }
        }
    }
}

@Composable
private fun AnchorDialog(current: Anchor?, onDismiss: () -> Unit, onPick: (Anchor) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
            Column(Modifier.padding(vertical = 24.dp)) {
                Text(
                    stringResource(R.string.reminder_anchor_title),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Text(
                    stringResource(R.string.reminder_anchor_hint),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 12.dp),
                )
                Anchor.entries.forEach { anchor ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .selectable(selected = anchor == current, role = Role.RadioButton) { onPick(anchor) }
                            .padding(horizontal = 16.dp),
                    ) {
                        RadioButton(selected = anchor == current, onClick = null)
                        Text(stringResource(anchor.label), fontSize = 16.sp, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                }
            }
        }
    }
}
