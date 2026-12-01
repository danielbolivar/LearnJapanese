package io.github.danielbolivar.learnjapanese.data

import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.AnswerRecord
import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import io.github.danielbolivar.learnjapanese.engine.SentenceId
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AnswerLogDayProgressTest {
    private val zone = ZoneId.of("America/Bogota")

    private class Log(vararg at: String, zone: ZoneId) : LearnerStore {
        private val records = at.map { AnswerRecord(SentenceId("s"), Answer.Understood, LocalDateTime.parse(it).atZone(zone).toInstant()) }
        override fun answers() = records
        override fun append(record: AnswerRecord) = error("read only")
    }

    @Test
    fun `a day with an answer is done`() {
        val progress = AnswerLogDayProgress(Log("2026-12-01T07:10", zone = zone)) { zone }
        assertTrue(progress.isDone(LocalDate.parse("2026-12-01")))
    }

    @Test
    fun `answers from other days don't count, using the learner's local day`() {
        // 23:30 in Bogota is already the next day in UTC; it still belongs to the 30th locally.
        val progress = AnswerLogDayProgress(Log("2026-11-30T23:30", zone = zone)) { zone }
        assertFalse(progress.isDone(LocalDate.parse("2026-12-01")))
        assertTrue(progress.isDone(LocalDate.parse("2026-11-30")))
    }

    @Test
    fun `nothing answered yet means not done`() {
        assertFalse(AnswerLogDayProgress(Log(zone = zone)) { zone }.isDone(LocalDate.parse("2026-12-01")))
    }
}
