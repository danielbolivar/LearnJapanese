package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WelcomeBackTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    private val content = FixtureContent(
        words = listOf(word(1, "水"), word(2, "です"), word(3, "お茶"), word(4, "本")),
        sentences = listOf(
            sentence("s1", "水", "です"), sentence("s2", "水", "です"),
            sentence("s3", "お茶", "です"), sentence("s4", "本", "です"),
        ),
    )

    private fun engineWithLessonOn(day: Instant): LearningEngine {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store, maxNewWordsPerLesson = 1)
        engine.recordAnswer(SentenceId("s1"), Answer.Understood, day)
        engine.finishLesson(day, ZoneOffset.UTC)
        return engine
    }

    @Test
    fun `days away counts the missed dates since the last lesson`() {
        val today = LocalDate.of(2026, 12, 10)
        assertEquals(0, streakOn(today, setOf(today.minusDays(1))).daysAway)
        assertEquals(3, streakOn(today, setOf(today.minusDays(4))).daysAway)
        assertEquals(0, streakOn(today, setOf(today.minusDays(4), today)).daysAway)
        assertEquals(0, streakOn(today, emptySet()).daysAway)
    }

    @Test
    fun `one missed day is not a gap, two are`() {
        assertFalse(engineWithLessonOn(day(1)).today(day(3), ZoneOffset.UTC).welcomeBack)
        assertTrue(engineWithLessonOn(day(1)).today(day(4), ZoneOffset.UTC).welcomeBack)
    }

    @Test
    fun `back after a gap, the lesson is reviews only`() {
        val lesson = engineWithLessonOn(day(1)).nextLesson(day(20))
        assertTrue(lesson.items.isNotEmpty())
        assertTrue(lesson.items.all { it.kind == ItemKind.Review })
    }

    @Test
    fun `on a normal day new words come too`() {
        val lesson = engineWithLessonOn(day(1)).nextLesson(day(2))
        assertTrue(lesson.items.any { it.kind == ItemKind.New })
    }
}
