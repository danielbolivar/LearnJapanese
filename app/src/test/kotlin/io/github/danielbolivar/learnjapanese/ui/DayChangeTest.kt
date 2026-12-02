package io.github.danielbolivar.learnjapanese.ui

import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class DayChangeTest {
    private val bogota = ZoneId.of("America/Bogota")

    @Test
    fun `late at night it waits until just after local midnight`() {
        val now = ZonedDateTime.of(2026, 12, 1, 23, 50, 0, 0, bogota)
        assertEquals(Duration.ofMinutes(10).plusSeconds(1), untilNextLocalDay(now))
    }

    @Test
    fun `early in the day it checks again within the hour`() {
        val now = ZonedDateTime.of(2026, 12, 1, 13, 0, 0, 0, bogota)
        assertEquals(Duration.ofHours(1), untilNextLocalDay(now))
    }

    @Test
    fun `midnight is the phone's local midnight, not UTC`() {
        // 23:30 in Bogota is already 04:30 UTC of the next day: the wait still ends at Bogota's midnight.
        val now = ZonedDateTime.of(2026, 12, 1, 23, 30, 0, 0, bogota)
        assertEquals(Duration.ofMinutes(30).plusSeconds(1), untilNextLocalDay(now))
    }
}
