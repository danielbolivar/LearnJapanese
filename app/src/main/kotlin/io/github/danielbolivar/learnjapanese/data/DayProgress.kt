package io.github.danielbolivar.learnjapanese.data

import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import java.time.LocalDate
import java.time.ZoneId

/**
 * Whether the learner already studied on a given local day. The daily reminder asks this before
 * showing anything. Blocking: call off the main thread.
 */
fun interface DayProgress {
    fun isDone(day: LocalDate): Boolean
}

/**
 * Until streaks (#8) record finished lessons and episodes, any answer given that day counts as
 * having studied. Swap this for the streak's own "day done" rule when it lands.
 */
class AnswerLogDayProgress(
    private val store: LearnerStore,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
) : DayProgress {
    override fun isDone(day: LocalDate): Boolean {
        val z = zone()
        return store.answers().any { it.at.atZone(z).toLocalDate() == day }
    }
}
