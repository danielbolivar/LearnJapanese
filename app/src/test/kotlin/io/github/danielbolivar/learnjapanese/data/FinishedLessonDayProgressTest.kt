package io.github.danielbolivar.learnjapanese.data

import io.github.danielbolivar.learnjapanese.engine.AnswerRecord
import io.github.danielbolivar.learnjapanese.engine.ExerciseResult
import io.github.danielbolivar.learnjapanese.engine.FinishedLesson
import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import java.time.Instant
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinishedLessonDayProgressTest {
    private class Lessons(vararg dates: String) : LearnerStore {
        // The instant is irrelevant: the date stored with the lesson decides the day.
        private val lessons = dates.map { FinishedLesson(Instant.parse("2026-12-01T04:00:00Z"), LocalDate.parse(it)) }
        override fun answers() = emptyList<AnswerRecord>()
        override fun append(record: AnswerRecord) = error("read only")
        override fun finishedLessons() = lessons
        override fun appendFinishedLesson(record: FinishedLesson) = error("read only")
        override fun exerciseResults() = emptyList<ExerciseResult>()
        override fun appendExerciseResult(result: ExerciseResult) = error("read only")
    }

    @Test
    fun `a day with a finished lesson is done`() {
        assertTrue(FinishedLessonDayProgress(Lessons("2026-12-01")).isDone(LocalDate.parse("2026-12-01")))
    }

    @Test
    fun `the date stored with the lesson counts, not the instant in another time zone`() {
        val progress = FinishedLessonDayProgress(Lessons("2026-11-30"))
        assertTrue(progress.isDone(LocalDate.parse("2026-11-30")))
        assertFalse(progress.isDone(LocalDate.parse("2026-12-01")))
    }

    @Test
    fun `no finished lesson yet means not done`() {
        assertFalse(FinishedLessonDayProgress(Lessons()).isDone(LocalDate.parse("2026-12-01")))
    }
}
