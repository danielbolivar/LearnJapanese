package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class TuningTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun minute(n: Long): Instant = day1.plus(Duration.ofMinutes(n))

    private val words = (1..12).map { word(it, "w$it") }
    private val content = FixtureContent(words = words, sentences = words.map { sentence("s-${it.lemma}", it.lemma) })

    private fun engineWith(right: Int, wrong: Int): LearningEngine {
        val store = InMemoryLearnerStore()
        repeat(right) { store.appendExerciseResult(ExerciseResult(ExerciseKind.MeaningPick, SentenceId("s-w1"), WordId("w1"), true, minute(it.toLong()))) }
        repeat(wrong) { store.appendExerciseResult(ExerciseResult(ExerciseKind.MeaningPick, SentenceId("s-w1"), WordId("w1"), false, minute(100L + it))) }
        return LearningEngine(content, store, maxNewWordsPerLesson = 4, exerciseKinds = ExerciseKind.entries.toSet())
    }

    @Test
    fun `too few answers change nothing`() = assertEquals(Tuning.Normal, engineWith(right = 2, wrong = 8).tuning())

    @Test
    fun `around 85 percent right stays as it is`() = assertEquals(Tuning.Normal, engineWith(right = 34, wrong = 6).tuning())

    @Test
    fun `under 80 percent right leans easier, with one new word less`() {
        val engine = engineWith(right = 28, wrong = 12)
        assertEquals(Tuning.Easier, engine.tuning())
        assertEquals(3, engine.nextLesson(minute(200)).newWords.size)
    }

    @Test
    fun `over 90 percent right leans harder`() = assertEquals(Tuning.Harder, engineWith(right = 38, wrong = 2).tuning())
}
