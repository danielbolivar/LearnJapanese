package io.github.danielbolivar.learnjapanese.ui

import java.time.Duration
import java.time.ZonedDateTime

/** Never wait longer than this for the next day, so a time zone change while the app is open is picked up. */
private val MAX_WAIT: Duration = Duration.ofHours(1)

/**
 * How long until the phone's local date changes after [now], capped at an hour. The streak is counted by
 * local calendar dates, so an open screen showing "done today" has to look again right after midnight.
 */
fun untilNextLocalDay(now: ZonedDateTime): Duration {
    val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    val wait = Duration.between(now, midnight)
    return if (wait > MAX_WAIT) MAX_WAIT else wait.plusSeconds(1)
}
