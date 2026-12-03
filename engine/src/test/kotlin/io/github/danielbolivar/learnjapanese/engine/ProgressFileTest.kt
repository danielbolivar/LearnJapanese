package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ProgressFileTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")

    private val content = FixtureContent(
        words = listOf(word(1, "はい"), word(2, "これ"), word(3, "は"), word(4, "水")),
        sentences = listOf(
            sentence("s-hai", "はい"),
            sentence("s-kore", "これ"),
            sentence("s-kore-wa", "これ", "は"),
            sentence("s-kore-wa-mizu", "これ", "は", "水"),
        ),
    )

    @Test
    fun `export then import into a fresh phone gives the same engine state`() {
        val original = InMemoryLearnerStore()
        val engine = LearningEngine(content, original)
        engine.recordAnswer(SentenceId("s-hai"), Answer.Understood, day1)
        engine.recordAnswer(SentenceId("s-kore"), Answer.NotUnderstood, day1.plusSeconds(30))

        val restored = InMemoryLearnerStore()
        engine.finishLesson(day1.plusSeconds(40), java.time.ZoneOffset.UTC)
        val file = ProgressFile.decode(ProgressFile.encode(ProgressData(original.answers(), original.finishedLessons())))
        file.answers.forEach(restored::append)
        file.finishedLessons.forEach(restored::appendFinishedLesson)
        val after = LearningEngine(content, restored)

        assertEquals(original.answers(), restored.answers())
        assertEquals(original.finishedLessons(), restored.finishedLessons())
        assertEquals(engine.progress(), after.progress())
        assertEquals(engine.today(day1.plusSeconds(60), java.time.ZoneOffset.UTC), after.today(day1.plusSeconds(60), java.time.ZoneOffset.UTC))
        assertEquals(engine.nextLesson(day1.plusSeconds(60)), after.nextLesson(day1.plusSeconds(60)))
    }

    @Test
    fun `a new learner exports an empty but valid file`() {
        assertEquals(ProgressData(emptyList()), ProgressFile.decode(ProgressFile.encode(ProgressData(emptyList()))))
    }

    @Test
    fun `windows line endings and a trailing blank line are fine`() {
        val text = "learnjapanese-progress\t1\r\nanswer\t1796115600000\ts-hai\tUnderstood\r\n\r\n"
        assertEquals(listOf(AnswerRecord(SentenceId("s-hai"), Answer.Understood, day1)), ProgressFile.decode(text).answers)
    }

    @Test
    fun `files that aren't ours are rejected`() {
        assertFailsWith<InvalidProgressFile> { ProgressFile.decode("") }
        assertFailsWith<InvalidProgressFile> { ProgressFile.decode("hello\nworld") }
        assertFailsWith<InvalidProgressFile> { ProgressFile.decode("PK\u0003\u0004 some zip bytes") }
    }

    @Test
    fun `one bad line rejects the whole file`() {
        val ok = "answer\t1796115600000\ts-hai\tUnderstood"
        for (bad in listOf("answer\tsoon\ts-hai\tUnderstood", "answer\t1\t\tUnderstood", "answer\t1\ts-hai\tMaybe", "review\t1\ts-hai", "lesson\t1\t2026-13-45", "lesson\tsoon\t2026-12-01")) {
            assertFailsWith<InvalidProgressFile>(bad) { ProgressFile.decode("learnjapanese-progress\t1\n$ok\n$bad\n") }
        }
    }

    @Test
    fun `a file from a newer app version says so`() {
        val error = assertFailsWith<InvalidProgressFile> { ProgressFile.decode("learnjapanese-progress\t6\n") }
        assertTrue(error.newerVersion)
    }

    @Test
    fun `a version 1 file with answers only still imports, with no finished lessons`() {
        val data = ProgressFile.decode("learnjapanese-progress\t1\nanswer\t1796115600000\ts-hai\tUnderstood\n")
        assertEquals(1, data.answers.size)
        assertEquals(emptyList(), data.finishedLessons)
    }

    @Test
    fun `listening check-ins survive export and import`() {
        val data = ProgressData(emptyList(), listeningChecks = listOf(ListeningCheck(day1, 8, 10)))
        assertEquals(data, ProgressFile.decode(ProgressFile.encode(data)))
    }

    @Test
    fun `grammar notes read survive export and import`() {
        val data = ProgressData(emptyList(), grammarNotes = listOf(GrammarNoteRead(GrammarPoint.Polite, day1)))
        assertEquals(data, ProgressFile.decode(ProgressFile.encode(data)))
    }
}
