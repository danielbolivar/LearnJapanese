package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HandsFreeTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private val words = (1..5).map { word(it, "w$it") }
    private val content = FixtureContent(words, words.map { sentence("s-${it.lemma}", it.lemma) } + sentence("s-new", "w1", "x"))

    @Test
    fun `hands-free plays only sentences of heard words, no repeats`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store)
        listOf("s-w1", "s-w2", "s-w3").forEachIndexed { i, s -> engine.recordAnswer(SentenceId(s), Answer.Understood, day1.plusSeconds(i.toLong())) }

        val sentences = engine.handsFreeSentences(day1.plus(Duration.ofDays(1)))

        assertEquals(3, sentences.size)
        assertEquals(sentences.size, sentences.distinct().size)
        assertTrue(sentences.all { it.wordIds.all { w -> w.value in setOf("w1", "w2", "w3") } })
    }

    @Test
    fun `a new learner has nothing to review hands-free`() =
        assertTrue(LearningEngine(content, InMemoryLearnerStore()).handsFreeSentences(day1).isEmpty())
}
