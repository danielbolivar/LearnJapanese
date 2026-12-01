package io.github.danielbolivar.learnjapanese.data

import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import java.time.LocalDate

/**
 * Whether the learner already studied on a given local day. The daily reminder asks this before
 * showing anything. Blocking: call off the main thread.
 */
fun interface DayProgress {
    fun isDone(day: LocalDate): Boolean
}

/**
 * The streak's own rule: a day is done when a lesson was finished on it, by the phone's date at the
 * moment it finished (stored with the lesson, so a later time zone change doesn't move it).
 */
class FinishedLessonDayProgress(private val store: LearnerStore) : DayProgress {
    override fun isDone(day: LocalDate): Boolean = store.finishedLessons().any { it.date == day }
}
