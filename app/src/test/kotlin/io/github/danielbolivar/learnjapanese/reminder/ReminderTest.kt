package io.github.danielbolivar.learnjapanese.reminder

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReminderTest {
    private val zone = ZoneId.of("America/Bogota")
    private fun at(text: String): ZonedDateTime = LocalDateTime.parse(text).atZone(zone)
    private val reminder = Reminder(enabled = true, time = LocalTime.of(20, 0))

    @Test
    fun `reminds later today when the time is still ahead`() {
        assertEquals(at("2026-12-01T20:00"), reminder.nextAfter(at("2026-12-01T09:30")))
    }

    @Test
    fun `reminds tomorrow once today's time has passed`() {
        assertEquals(at("2026-12-02T20:00"), reminder.nextAfter(at("2026-12-01T21:15")))
    }

    @Test
    fun `exactly at the time means tomorrow, so an alarm never repeats itself`() {
        assertEquals(at("2026-12-02T20:00"), reminder.nextAfter(at("2026-12-01T20:00")))
    }

    @Test
    fun `a time that a clock change skips moves forward instead of disappearing`() {
        val madrid = ZoneId.of("Europe/Madrid")
        val early = Reminder(enabled = true, time = LocalTime.of(2, 30))
        val next = early.nextAfter(LocalDateTime.parse("2026-03-29T00:00").atZone(madrid))
        assertEquals(LocalDateTime.parse("2026-03-29T03:30"), next.toLocalDateTime())
    }
}
