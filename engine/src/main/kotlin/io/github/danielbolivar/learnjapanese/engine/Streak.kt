package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * A lesson the learner finished. [date] is the phone's local calendar date at the moment of finishing,
 * kept as it was so that a later timezone change never moves a day that already happened.
 */
data class FinishedLesson(val at: Instant, val date: LocalDate)

/** How one calendar date looks in the learner's streak history. */
enum class DayState {
    /** At least one lesson was finished that date. */
    Done,

    /** No lesson, but the date was frozen automatically: one of up to 3 missed dates in a row. */
    Frozen,

    /** No lesson and no freeze left: the 4th (or later) missed date in a row. */
    Missed,

    /** Today, with no lesson finished yet. It breaks nothing. */
    Pending,

    /** Before the learner's first finished lesson. */
    NotStarted,
}

data class StreakDay(val date: LocalDate, val state: DayState)

/**
 * The learner's day as the streak sees it.
 *
 * [streak] is the number of done dates in the current unbroken run. Frozen dates keep the run alive but
 * do not add to it, so the number always means "days I actually listened". Today not being done yet
 * never breaks anything: the streak still shows the run up to the last done date.
 */
data class Today(
    /** The local calendar date this was computed for. */
    val date: LocalDate,
    val streak: Int,
    /** Whether a lesson was already finished today. */
    val doneToday: Boolean,
    /** Dates frozen inside the current run, oldest first. Empty when there is no current run. */
    val frozenDates: List<LocalDate>,
    /** The last [HISTORY_DAYS] dates, oldest first, ending with today. */
    val recentDays: List<StreakDay>,
) {
    companion object {
        const val HISTORY_DAYS = 28
    }
}

/** Up to this many missed dates in a row are frozen; one more breaks the streak. */
private const val MAX_FROZEN_IN_A_ROW = 3

/**
 * The streak on local date [today], given the local dates on which lessons were finished.
 * Pure: no clock and no timezone, those were resolved when each lesson was recorded.
 */
internal fun streakOn(today: LocalDate, doneDates: Set<LocalDate>): Today {
    val done = doneDates.sorted()
    // A date after today can only come from flying west after finishing a lesson: it counts as today.
    val doneToday = done.any { it >= today }

    var streak = 0
    val frozen = mutableListOf<LocalDate>()
    val latest = done.lastOrNull()
    if (latest != null && missedBetween(latest, today) <= MAX_FROZEN_IN_A_ROW) {
        frozen += datesBetween(latest, today)
        streak = 1
        for (i in done.size - 2 downTo 0) {
            val earlier = done[i]
            val later = done[i + 1]
            if (missedBetween(earlier, later) > MAX_FROZEN_IN_A_ROW) break
            frozen += datesBetween(earlier, later)
            streak++
        }
    }

    val first = done.firstOrNull()
    val recentDays = (Today.HISTORY_DAYS - 1 downTo 0).map { back ->
        val date = today.minusDays(back.toLong())
        val state = when {
            date in doneDates -> DayState.Done
            date == today -> DayState.Pending
            first == null || date < first -> DayState.NotStarted
            else -> {
                val previousDone = done.last { it < date }
                if (ChronoUnit.DAYS.between(previousDone, date) <= MAX_FROZEN_IN_A_ROW) DayState.Frozen else DayState.Missed
            }
        }
        StreakDay(date, state)
    }

    return Today(
        date = today,
        streak = streak,
        doneToday = doneToday,
        frozenDates = frozen.sorted(),
        recentDays = recentDays,
    )
}

/** How many whole dates lie strictly between [earlier] and [later]. Today itself is never counted as missed. */
private fun missedBetween(earlier: LocalDate, later: LocalDate): Long =
    maxOf(0L, ChronoUnit.DAYS.between(earlier, later) - 1)

private fun datesBetween(earlier: LocalDate, later: LocalDate): List<LocalDate> =
    (1..missedBetween(earlier, later)).map { earlier.plusDays(it) }
