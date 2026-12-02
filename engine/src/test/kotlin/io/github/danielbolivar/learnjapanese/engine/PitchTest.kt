package io.github.danielbolivar.learnjapanese.engine

import kotlin.test.Test
import kotlin.test.assertEquals

class PitchTest {
    @Test
    fun `the pitch line reads as accent phrases of high and low morae`() {
        val sentence = sentence("s", "本").copy(pitch = "わLたHしHのH ほHんLでLすL")

        val phrases = sentence.pitchPhrases()

        assertEquals(2, phrases.size)
        assertEquals(listOf("わ", "た", "し", "の"), phrases[0].map { it.kana })
        assertEquals(listOf(false, true, true, true), phrases[0].map { it.high })
        assertEquals(PitchMora("ほ", true), phrases[1][0])
    }

    @Test
    fun `small kana stay with their mora and a bundle without pitch has no line`() {
        assertEquals(listOf(PitchMora("ちょ", true), PitchMora("っ", false)), sentence("s", "x").copy(pitch = "ちょHっL").pitchPhrases().single())
        assertEquals(emptyList(), sentence("s", "x").pitchPhrases())
    }
}
