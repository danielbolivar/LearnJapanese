package io.github.danielbolivar.learnjapanese.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.danielbolivar.learnjapanese.R

/**
 * DM Sans (SIL Open Font License, see assets/licenses) for Latin text. It is one variable font file,
 * so each weight is a setting on it. Japanese has no glyphs in it and falls back to the system's
 * Noto Sans CJK, the lettering the owner picked for Japanese.
 */
@OptIn(ExperimentalTextApi::class)
val DmSans = FontFamily(
    listOf(400, 500, 600, 700, 800).map { w ->
        Font(R.font.dm_sans, weight = FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

fun appTypography(): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = DmSans),
        displayMedium = base.displayMedium.copy(fontFamily = DmSans),
        displaySmall = base.displaySmall.copy(fontFamily = DmSans),
        headlineLarge = base.headlineLarge.copy(fontFamily = DmSans),
        headlineMedium = base.headlineMedium.copy(fontFamily = DmSans),
        headlineSmall = base.headlineSmall.copy(fontFamily = DmSans),
        titleLarge = base.titleLarge.copy(fontFamily = DmSans),
        titleMedium = base.titleMedium.copy(fontFamily = DmSans),
        titleSmall = base.titleSmall.copy(fontFamily = DmSans),
        bodyLarge = base.bodyLarge.copy(fontFamily = DmSans),
        bodyMedium = base.bodyMedium.copy(fontFamily = DmSans),
        bodySmall = base.bodySmall.copy(fontFamily = DmSans),
        labelLarge = base.labelLarge.copy(fontFamily = DmSans),
        labelMedium = base.labelMedium.copy(fontFamily = DmSans),
        labelSmall = base.labelSmall.copy(fontFamily = DmSans),
    )
}
