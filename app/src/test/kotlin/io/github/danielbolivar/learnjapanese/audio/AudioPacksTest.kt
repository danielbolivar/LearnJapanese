package io.github.danielbolivar.learnjapanese.audio

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AudioPacksTest {
    @Test
    fun `a pack may only hold plain file names`() {
        assertTrue(AudioPacks.isPlainFileName("w012-1.opus"))
        assertTrue(AudioPacks.isPlainFileName("entry-0017db493fdd.opus"))
        assertFalse(AudioPacks.isPlainFileName("../learner.db"))
        assertFalse(AudioPacks.isPlainFileName("audio/w012-1.opus"))
        assertFalse(AudioPacks.isPlainFileName("..\\x"))
        assertFalse(AudioPacks.isPlainFileName(""))
    }
}
