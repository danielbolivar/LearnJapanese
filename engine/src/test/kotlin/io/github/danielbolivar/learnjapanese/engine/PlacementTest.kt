package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlacementTestTest {
    private val now = Instant.parse("2026-12-01T10:00:00Z")

    /** 100 words; sentence "s<i>" teaches word w<i> with the word before it. */
    private val words = (1..100).map { word(it, "w$it") }
    private val sentences = (1..100).map { i -> if (i == 1) sentence("s1", "w1") else sentence("s$i", "w${i - 1}", "w$i") }
    private fun engine(store: LearnerStore = InMemoryLearnerStore()) =
        LearningEngine(FixtureContent(words, sentences), store, maxNewWordsPerLesson = 8)

    /** Answers as a learner who understands every sentence whose words are all within the first [level] words. */
    private fun take(level: Int): Pair<Int, Int> {
        val test = engine().placementTest()
        var asked = 0
        while (true) {
            val s = test.next() ?: break
            test.answer(s.wordIds.all { it.value.drop(1).toInt() <= level })
            asked++
        }
        return test.wordsPlaced to asked
    }

    @Test
    fun `a beginner is placed at the start`() {
        val (placed, asked) = take(0)
        assertEquals(0, placed)
        assertTrue(asked <= PlacementTest.MAX_PROBES)
    }

    @Test
    fun `a middle learner is placed within one lesson below their level`() {
        val (placed, asked) = take(50)
        assertTrue(placed in 42..50, "placed $placed")
        assertTrue(asked <= PlacementTest.MAX_PROBES)
    }

    @Test
    fun `a learner who understands everything is placed near the end`() {
        val (placed, _) = take(100)
        assertTrue(placed >= 92, "placed $placed")
    }

    @Test
    fun `placed words come back as reviews and the next new word follows them`() {
        val store = InMemoryLearnerStore()
        val engine = engine(store)
        engine.applyPlacement(20, now)

        assertEquals(20, engine.progress().wordsHeard)
        assertEquals(WordStatus.Heard, engine.wordStatus(WordId("w5")))
        assertEquals("w21", engine.nextLesson(now).newWords.first().lemma)
        val later = engine.nextLesson(now.plusSeconds(30L * 24 * 3600))
        assertTrue(later.reviews > 0)
    }

    @Test
    fun `skipping starts from zero`() {
        val store = InMemoryLearnerStore()
        val engine = engine(store)
        engine.applyPlacement(0, now)

        assertTrue(store.answers().isEmpty())
        assertEquals("w1", engine.nextLesson(now).newWords.first().lemma)
    }
}
