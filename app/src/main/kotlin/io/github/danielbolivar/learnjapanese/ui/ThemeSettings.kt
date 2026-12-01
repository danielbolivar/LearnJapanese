package io.github.danielbolivar.learnjapanese.ui

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The learner's color and light/dark choice, saved on the device. */
class ThemeSettings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _choice = MutableStateFlow(ThemeChoice.parse(prefs.getString(KEY_PALETTE, null), prefs.getString(KEY_MODE, null)))
    val choice: StateFlow<ThemeChoice> = _choice.asStateFlow()

    fun set(choice: ThemeChoice) {
        _choice.value = choice
        prefs.edit().putString(KEY_PALETTE, choice.palette.name).putString(KEY_MODE, choice.mode.name).apply()
    }

    private companion object {
        const val KEY_PALETTE = "palette"
        const val KEY_MODE = "theme_mode"
    }
}
