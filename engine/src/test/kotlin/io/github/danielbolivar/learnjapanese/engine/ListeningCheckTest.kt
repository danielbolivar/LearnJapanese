package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ListeningCheckTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    /** 70 words, each taught alone, plus 20 two-word sentences nobody has answered yet. */
    private val words = (1..70).map { word(it, "w$it") }
    private val teaching = words.map { sentence("t-${it.lemma}", it.lemma) }
    private val unseen = (1..20).map { sentence("u$it", "w$it", "w${it + 1}") }
    private val store = InMemoryLearnerStore()
    private val engine = LearningEngine(FixtureContent(words, teaching + unseen), store)

    private fun hearAll() = teaching.forEachIndexed { i, s -> engine.recordAnswer(s.id, Answer.Understood, day1.plusSeconds(i.toLong())) }

    @Test
    fun `not due before enough words are heard`() = assertFalse(engine.listeningCheckDue(day(1)))

    @Test
    fun `due once enough words are heard, then again two weeks after the last one`() {
        hearAll()
        assertTrue(engine.listeningCheckDue(day(2)))

        engine.recordListeningCheck(ListeningCheck(day(2), 7, 10))
        assertFalse(engine.listeningCheckDue(day(10)))
        assertTrue(engine.listeningCheckDue(day(16)))
    }

    @Test
    fun `a check-in uses only unseen sentences, near native speed`() {
        hearAll()
        val check = engine.listeningCheck(day(2))

        assertTrue(check.checkIn)
        assertEquals(CHECK_IN_SENTENCES, check.items.size)
        assertTrue(check.items.all { it.sentence.id.value.startsWith("u") && it.pace == Pace.STEP_2 })
        assertTrue(check.repeats.isEmpty())
    }
}
