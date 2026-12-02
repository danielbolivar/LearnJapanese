package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StreakTest {
    private val bogota = ZoneId.of("America/Bogota") // UTC-5, no daylight saving
    private val tokyo = ZoneId.of("Asia/Tokyo") // UTC+9

    private fun newEngine() = LearningEngine(FixtureContent(emptyList(), emptyList()), InMemoryLearnerStore())

    private val engine = newEngine()

    /** The instant at which the wall clock in [zone] shows [localDateTime]. */
    private fun at(localDateTime: String, zone: ZoneId = bogota): Instant =
        LocalDateTime.parse(localDateTime).atZone(zone).toInstant()

    private fun date(text: String) = LocalDate.parse(text)

    private fun finishOn(vararg days: String) = days.forEach { engine.finishLesson(at("${it}T10:00"), bogota) }

    @Test
    fun `a new learner has no streak and today is not done`() {
        val today = engine.today(at("2026-12-01T10:00"), bogota)

        assertEquals(date("2026-12-01"), today.date)
        assertEquals(0, today.streak)
        assertFalse(today.doneToday)
        assertEquals(emptyList(), today.frozenDates)
    }

    @Test
    fun `finishing a lesson marks today as done and starts a streak of one day`() {
        engine.finishLesson(at("2026-12-01T10:00"), bogota)

        val today = engine.today(at("2026-12-01T10:05"), bogota)

        assertEquals(1, today.streak)
        assertTrue(today.doneToday)
    }

    @Test
    fun `several lessons on the same day count once`() {
        engine.finishLesson(at("2026-12-01T08:00"), bogota)
        engine.finishLesson(at("2026-12-01T13:00"), bogota)
        engine.finishLesson(at("2026-12-01T22:00"), bogota)

        assertEquals(1, engine.today(at("2026-12-01T23:00"), bogota).streak)
    }

    @Test
    fun `consecutive done days add up`() {
        finishOn("2026-12-01", "2026-12-02", "2026-12-03")

        assertEquals(3, engine.today(at("2026-12-03T20:00"), bogota).streak)
    }

    @Test
    fun `days follow the local calendar, so 23_59 and 00_01 are two different days`() {
        engine.finishLesson(at("2026-12-01T23:59"), bogota)
        engine.finishLesson(at("2026-12-02T00:01"), bogota)

        val today = engine.today(at("2026-12-02T00:02"), bogota)

        assertEquals(2, today.streak)
        assertTrue(today.doneToday)
    }

    @Test
    fun `the local date counts, not the UTC date`() {
        // 20:00 in Bogota is already 01:00 the next day in UTC; the lessons are still on different local days.
        engine.finishLesson(at("2026-12-01T20:00"), bogota)
        engine.finishLesson(at("2026-12-02T09:00"), bogota)

        assertEquals(2, engine.today(at("2026-12-02T10:00"), bogota).streak)
    }

    @Test
    fun `a lesson late at night does not make the next morning done`() {
        engine.finishLesson(at("2026-12-01T23:59"), bogota)

        val today = engine.today(at("2026-12-02T00:01"), bogota)

        assertFalse(today.doneToday)
        assertEquals(1, today.streak)
    }

    @Test
    fun `a lesson at 1 pm is due again any time the next day, not 24 hours later`() {
        engine.finishLesson(at("2026-12-01T13:00"), bogota)

        // Next morning, before 13:00: the streak holds and the new day simply asks for a lesson.
        val morning = engine.today(at("2026-12-02T08:00"), bogota)
        assertEquals(1, morning.streak)
        assertFalse(morning.doneToday)
        assertEquals(emptyList(), morning.frozenDates)

        // A lesson late that next evening, well past 24 hours, still makes it two days in a row.
        engine.finishLesson(at("2026-12-02T23:30"), bogota)
        val night = engine.today(at("2026-12-02T23:45"), bogota)
        assertEquals(2, night.streak)
        assertTrue(night.doneToday)
        assertEquals(emptyList(), night.frozenDates)
    }

    @Test
    fun `today not done yet keeps yesterday's streak and breaks nothing`() {
        finishOn("2026-11-29", "2026-11-30")

        val today = engine.today(at("2026-12-01T21:00"), bogota)

        assertEquals(2, today.streak)
        assertFalse(today.doneToday)
        assertEquals(emptyList(), today.frozenDates)
        assertEquals(DayState.Pending, today.recentDays.last().state)
        assertEquals(DayState.Done, today.recentDays[today.recentDays.size - 2].state)
    }

    @Test
    fun `one, two or three missed days are frozen and keep the streak alive`() {
        for (missed in 1..3) {
            val engine = newEngine()
            val first = date("2026-12-01")
            val back = first.plusDays(missed + 1L)
            engine.finishLesson(at("${first}T10:00"), bogota)
            engine.finishLesson(at("${back}T10:00"), bogota)

            val today = engine.today(at("${back}T11:00"), bogota)

            assertEquals(2, today.streak, "after $missed missed days")
            assertEquals((1..missed).map { first.plusDays(it.toLong()) }, today.frozenDates)
        }
    }

    @Test
    fun `missed days are frozen right away, before the learner comes back`() {
        finishOn("2026-12-01")

        val today = engine.today(at("2026-12-04T09:00"), bogota)

        assertEquals(1, today.streak)
        assertFalse(today.doneToday)
        assertEquals(listOf(date("2026-12-02"), date("2026-12-03")), today.frozenDates)
    }

    @Test
    fun `with three frozen days a lesson today still saves the streak`() {
        finishOn("2026-12-01")

        val today = engine.today(at("2026-12-05T22:00"), bogota)

        assertEquals(1, today.streak)
        assertEquals(listOf(date("2026-12-02"), date("2026-12-03"), date("2026-12-04")), today.frozenDates)
    }

    @Test
    fun `the fourth missed day in a row breaks the streak`() {
        finishOn("2026-11-30", "2026-12-01")

        val today = engine.today(at("2026-12-06T09:00"), bogota)

        assertEquals(0, today.streak)
        assertEquals(emptyList(), today.frozenDates)
    }

    @Test
    fun `after a broken streak a new one starts from the next done day`() {
        finishOn("2026-11-30", "2026-12-01", "2026-12-06", "2026-12-07")

        val today = engine.today(at("2026-12-07T12:00"), bogota)

        assertEquals(2, today.streak)
        assertEquals(emptyList(), today.frozenDates)
    }

    @Test
    fun `frozen days keep the streak alive but do not add to it`() {
        finishOn("2026-12-01", "2026-12-02", "2026-12-05", "2026-12-06", "2026-12-08")

        val today = engine.today(at("2026-12-08T12:00"), bogota)

        assertEquals(5, today.streak)
        assertEquals(listOf(date("2026-12-03"), date("2026-12-04"), date("2026-12-07")), today.frozenDates)
    }

    @Test
    fun `a timezone change does not move days that already happened`() {
        // Last lesson of the day in Bogota, then the learner flies to Tokyo, where it is already the next afternoon.
        // Read in Tokyo time, both lessons would fall on December 2nd.
        engine.finishLesson(at("2026-12-01T23:00", bogota), bogota)
        engine.finishLesson(at("2026-12-02T18:00", tokyo), tokyo)

        val today = engine.today(at("2026-12-02T19:00", tokyo), tokyo)

        assertEquals(2, today.streak)
        assertTrue(today.doneToday)
    }

    @Test
    fun `a lesson stored on a later date than today, after flying west, still counts as done`() {
        engine.finishLesson(at("2026-12-02T08:00", tokyo), tokyo)

        // Back in Bogota it is still the evening of December 1st.
        val today = engine.today(at("2026-12-01T19:00", bogota), bogota)

        assertEquals(1, today.streak)
        assertTrue(today.doneToday)
    }

    @Test
    fun `recent days show the last four weeks as done, frozen, missed or not started yet`() {
        finishOn("2026-11-10", "2026-11-15", "2026-11-16", "2026-11-18")

        val today = engine.today(at("2026-11-22T10:00"), bogota)

        val days = today.recentDays
        assertEquals(28, days.size)
        assertEquals(date("2026-10-26"), days.first().date)
        assertEquals(date("2026-11-22"), days.last().date)
        val byDate = days.associate { it.date to it.state }
        assertEquals(DayState.NotStarted, byDate[date("2026-11-09")])
        assertEquals(DayState.Done, byDate[date("2026-11-10")])
        assertEquals(DayState.Frozen, byDate[date("2026-11-11")])
        assertEquals(DayState.Frozen, byDate[date("2026-11-13")])
        assertEquals(DayState.Missed, byDate[date("2026-11-14")])
        assertEquals(DayState.Done, byDate[date("2026-11-15")])
        assertEquals(DayState.Frozen, byDate[date("2026-11-17")])
        assertEquals(DayState.Frozen, byDate[date("2026-11-21")])
        assertEquals(DayState.Pending, byDate[date("2026-11-22")])
        assertEquals(3, today.streak)
    }
}
