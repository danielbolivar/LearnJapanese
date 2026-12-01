package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The colors the learner can pick. Each one has a light and a dark version. */
enum class AppPalette { Indigo, Matcha, Sakura, Gold, Violet }

/** Light, dark, or whatever the phone uses. */
enum class ThemeMode { System, Light, Dark }

data class ThemeChoice(val palette: AppPalette = AppPalette.Indigo, val mode: ThemeMode = ThemeMode.System) {
    companion object {
        /** Reads a saved choice; anything unknown (an older or newer app version) falls back to the default. */
        fun parse(palette: String?, mode: String?) = ThemeChoice(
            palette = AppPalette.entries.firstOrNull { it.name == palette } ?: AppPalette.Indigo,
            mode = ThemeMode.entries.firstOrNull { it.name == mode } ?: ThemeMode.System,
        )
    }
}

/** The few roles the screens use, kept close to the design boards. */
private data class Tones(
    val bg: Long, val surface: Long, val ink: Long, val muted: Long, val rail: Long,
    val accent: Long, val onAccent: Long, val accentSoft: Long, val accentDeep: Long,
)

private fun tones(palette: AppPalette, dark: Boolean): Tones = when (palette) {
    AppPalette.Indigo -> if (!dark) {
        Tones(0xFFF3F5FA, 0xFFFFFFFF, 0xFF1A2342, 0xFF5C6584, 0xFFD5DAE8, 0xFF2F55C8, 0xFFFFFFFF, 0xFFDCE4FA, 0xFF2445A8)
    } else {
        Tones(0xFF0F1424, 0xFF1A2138, 0xFFE7EAF5, 0xFF9AA3C0, 0xFF2C3550, 0xFF8EA6FF, 0xFF0F1424, 0xFF22305E, 0xFFB7C7FF)
    }
    AppPalette.Matcha -> if (!dark) {
        Tones(0xFFF2F4EC, 0xFFFFFFFF, 0xFF1F2A21, 0xFF5E6B5F, 0xFFD6DECF, 0xFF4C8A3F, 0xFFFFFFFF, 0xFFDCEBD2, 0xFF3A6E30)
    } else {
        Tones(0xFF111712, 0xFF1C241D, 0xFFE5ECE3, 0xFF9CAE9C, 0xFF2D3A2E, 0xFF86C276, 0xFF0F1A0D, 0xFF23401F, 0xFFB3DDA6)
    }
    AppPalette.Sakura -> if (!dark) {
        Tones(0xFFFBF4F5, 0xFFFFFFFF, 0xFF2B2326, 0xFF74666B, 0xFFEDDCE0, 0xFFD44C6C, 0xFFFFFFFF, 0xFFF9D9E1, 0xFFB23A57)
    } else {
        Tones(0xFF1A1214, 0xFF261B1E, 0xFFF3E7EA, 0xFFBBA3AA, 0xFF3D2C31, 0xFFF08AA3, 0xFF2A0E16, 0xFF4A2230, 0xFFF7B5C5)
    }
    AppPalette.Gold -> if (!dark) {
        Tones(0xFFF7F4EC, 0xFFFFFFFF, 0xFF1A2040, 0xFF5C6584, 0xFFE2DCCB, 0xFFE0AE45, 0xFF1A2040, 0xFFF5E6C2, 0xFF8A6414)
    } else {
        Tones(0xFF0E1330, 0xFF1A2150, 0xFFEEF0FA, 0xFF9AA1D0, 0xFF2A3160, 0xFFF5C66B, 0xFF0E1330, 0xFF3B3A5A, 0xFFF5C66B)
    }
    AppPalette.Violet -> if (!dark) {
        Tones(0xFFF6F3FB, 0xFFFFFFFF, 0xFF221B30, 0xFF6A6280, 0xFFE3DCF0, 0xFF6A4FD6, 0xFFFFFFFF, 0xFFE6DFFB, 0xFF5638BF)
    } else {
        Tones(0xFF15111F, 0xFF211B2E, 0xFFECE7F6, 0xFFA9A0C2, 0xFF342B48, 0xFFA895FF, 0xFF1A1033, 0xFF36295E, 0xFFCBBFFF)
    }
}

/** The accent of a palette, for the swatches in the color picker. */
fun AppPalette.swatch(dark: Boolean): Color = Color(tones(this, dark).accent)

fun colorScheme(palette: AppPalette, dark: Boolean): ColorScheme {
    val t = tones(palette, dark)
    val bg = Color(t.bg)
    val surface = Color(t.surface)
    val ink = Color(t.ink)
    val muted = Color(t.muted)
    val rail = Color(t.rail)
    val accent = Color(t.accent)
    val onAccent = Color(t.onAccent)
    val soft = Color(t.accentSoft)
    val deep = Color(t.accentDeep)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent, onPrimary = onAccent,
        primaryContainer = soft, onPrimaryContainer = deep,
        secondary = ink, onSecondary = bg,
        secondaryContainer = surface, onSecondaryContainer = ink,
        tertiary = deep, onTertiary = onAccent,
        background = bg, onBackground = ink,
        surface = bg, onSurface = ink,
        surfaceVariant = surface, onSurfaceVariant = muted,
        surfaceContainerLowest = surface, surfaceContainerLow = surface,
        surfaceContainer = surface, surfaceContainerHigh = surface, surfaceContainerHighest = surface,
        surfaceBright = surface, surfaceDim = bg,
        inverseSurface = ink, inverseOnSurface = bg,
        outline = ink, outlineVariant = rail,
    )
}

@Composable
fun ThemeChoice.isDark(): Boolean = when (mode) {
    ThemeMode.System -> isSystemInDarkTheme()
    ThemeMode.Light -> false
    ThemeMode.Dark -> true
}

/** Material 3 Expressive with the palette and mode the learner picked. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LearnJapaneseTheme(choice: ThemeChoice, content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = colorScheme(choice.palette, choice.isDark()),
        motionScheme = MotionScheme.expressive(),
        typography = appTypography(),
        content = content,
    )
}
