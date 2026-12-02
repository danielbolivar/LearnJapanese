package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaceTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    private val content = FixtureContent(
        words = listOf(word(1, "水"), word(2, "です"), word(3, "お茶")),
        sentences = listOf(
            sentence("s1", "水", "です"), sentence("s2", "水", "です"), sentence("s3", "水", "です"),
            sentence("s4", "お茶", "です"),
        ),
    )

    @Test
    fun `the ladder never reaches natural speed`() {
        assertEquals(1f, Pace.forStability(0.0))
        assertEquals(Pace.STEP_1, Pace.forStability(Pace.STEP_1_DAYS))
        assertEquals(Pace.STEP_2, Pace.forStability(10_000.0))
        assertTrue(Pace.forStability(10_000.0) < 1.25f, "1.25 is natural speed for audio recorded at 0.8x")
    }

    @Test
    fun `new words play as recorded`() {
        val lesson = LearningEngine(content, InMemoryLearnerStore()).nextLesson(day(1))
        assertTrue(lesson.items.all { it.pace == 1f })
    }

    @Test
    fun `a review of words that grew strong plays faster`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store)
        // Heard right many times, far apart: 水 and です grow strong.
        var at = day(1)
        for (gap in listOf(1L, 3, 8, 20, 45)) {
            engine.recordAnswer(SentenceId("s1"), Answer.Understood, at)
            at = at.plus(Duration.ofDays(gap))
        }
        val review = engine.nextLesson(at.plus(Duration.ofDays(200))).items.first { it.kind == ItemKind.Review }
        assertTrue(review.pace > 1f)
    }

    @Test
    fun `a word that just went wrong comes back at recorded pace`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store)
        var at = day(1)
        for (gap in listOf(1L, 3, 8, 20, 45)) {
            engine.recordAnswer(SentenceId("s1"), Answer.Understood, at)
            at = at.plus(Duration.ofDays(gap))
        }
        engine.recordExercise(ExerciseResult(ExerciseKind.MeaningPick, SentenceId("s2"), WordId("水"), right = false, at = at))
        val items = engine.nextLesson(at.plus(Duration.ofDays(1))).items.filter { it.word.id == WordId("水") }
        assertTrue(items.all { it.pace == 1f })
    }
}
