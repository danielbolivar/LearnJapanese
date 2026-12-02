package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReadingTest {
    private val now = Instant.parse("2026-12-01T15:00:00Z")
    private val words = listOf(
        word(1, "水", "みず"), word(2, "本", "ほん"), word(3, "猫", "ねこ"), word(4, "犬", "いぬ"),
        word(5, "コーヒー", "こーひー"), word(6, "は", "は").copy(partOfSpeech = "助詞-係助詞"),
    )
    private val sentences = words.map { sentence("s-${it.lemma}", listOf(token(it.lemma, it.reading))) }
    private val store = InMemoryLearnerStore()
    private val engine = LearningEngine(FixtureContent(words, sentences), store)

    private fun hear(vararg lemmas: String, at: Instant = now) = lemmas.forEachIndexed { i, lemma ->
        engine.recordAnswer(SentenceId("s-$lemma"), Answer.Understood, at.plusSeconds(i.toLong()))
    }

    @Test
    fun `nothing to read before enough words have been heard`() {
        hear("水", "本")

        assertEquals(emptyList(), engine.readingItems("es"))
    }

    @Test
    fun `young words are read in kana and keep katakana, particles are left out`() {
        hear("水", "本", "猫", "コーヒー", "は")

        val items = engine.readingItems("en", random = Random(1))

        assertTrue(items.all { it.script == ReadingScript.Kana })
        assertEquals(setOf("みず", "ほん", "ねこ", "コーヒー"), items.map { it.written }.toSet())
        for (item in items) {
            assertEquals(3, item.options.size)
            assertTrue(item.answer in item.options)
            assertEquals(item.word.meanings["en"], item.answer)
        }
    }

    @Test
    fun `strong words are read with their kanji, picking the reading`() {
        // Heard right again and again over months: memory grows past the kanji threshold.
        var at = now
        repeat(6) {
            hear("水", "本", "猫", "犬", at = at)
            at = at.plus(Duration.ofDays(60))
        }

        val items = engine.readingItems("es", count = 4, random = Random(2))

        val kanji = items.filter { it.script == ReadingScript.Kanji }
        assertEquals(2, kanji.size)
        for (item in kanji) {
            assertTrue(item.written.any(::isKanji))
            assertEquals(item.reading, item.answer)
            assertTrue(item.options.all { o -> o.none(::isKanji) })
        }
    }
}
