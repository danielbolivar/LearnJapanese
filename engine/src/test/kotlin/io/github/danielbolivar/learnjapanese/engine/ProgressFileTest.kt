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
        ProgressFile.decode(ProgressFile.encode(original.answers())).forEach(restored::append)
        val after = LearningEngine(content, restored)

        assertEquals(original.answers(), restored.answers())
        assertEquals(engine.progress(), after.progress())
        assertEquals(engine.nextLesson(day1.plusSeconds(60)), after.nextLesson(day1.plusSeconds(60)))
    }

    @Test
    fun `a new learner exports an empty but valid file`() {
        assertEquals(emptyList(), ProgressFile.decode(ProgressFile.encode(emptyList())))
    }

    @Test
    fun `windows line endings and a trailing blank line are fine`() {
        val text = "learnjapanese-progress\t1\r\nanswer\t1796115600000\ts-hai\tUnderstood\r\n\r\n"
        assertEquals(listOf(AnswerRecord(SentenceId("s-hai"), Answer.Understood, day1)), ProgressFile.decode(text))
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
        for (bad in listOf("answer\tsoon\ts-hai\tUnderstood", "answer\t1\t\tUnderstood", "answer\t1\ts-hai\tMaybe", "review\t1\ts-hai")) {
            assertFailsWith<InvalidProgressFile>(bad) { ProgressFile.decode("learnjapanese-progress\t1\n$ok\n$bad\n") }
        }
    }

    @Test
    fun `a file from a newer app version says so`() {
        val error = assertFailsWith<InvalidProgressFile> { ProgressFile.decode("learnjapanese-progress\t2\n") }
        assertTrue(error.newerVersion)
    }
}
