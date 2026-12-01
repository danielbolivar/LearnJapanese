package io.github.danielbolivar.learnjapanese.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ThemeChoiceTest {
    @Test
    fun `a saved choice is read back`() {
        assertEquals(ThemeChoice(AppPalette.Matcha, ThemeMode.Dark), ThemeChoice.parse("Matcha", "Dark"))
    }

    @Test
    fun `nothing saved yet means indigo following the phone`() {
        assertEquals(ThemeChoice(AppPalette.Indigo, ThemeMode.System), ThemeChoice.parse(null, null))
    }

    @Test
    fun `an unknown saved value falls back to the default for that part only`() {
        assertEquals(ThemeChoice(AppPalette.Indigo, ThemeMode.Light), ThemeChoice.parse("Teal", "Light"))
    }
}
