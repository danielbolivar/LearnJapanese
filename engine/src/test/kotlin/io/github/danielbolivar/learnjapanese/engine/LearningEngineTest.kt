package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class LearningEngineTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")

    private val content = FixtureContent(
        words = listOf(word(1, "はい"), word(2, "これ"), word(3, "は"), word(4, "水")),
        sentences = listOf(
            sentence("s-kore-wa-mizu", "これ", "は", "水"),
            sentence("s-hai", "はい"),
            sentence("s-kore", "これ"),
            sentence("s-kore-wa", "これ", "は"),
            sentence("s-mizu", "水"),
        ),
    )

    private fun newWords(lesson: Lesson) = lesson.items.map { it.newWord.lemma }
    private fun sentenceIds(lesson: Lesson) = lesson.items.map { it.sentence.id.value }

    @Test
    fun `a new learner's first lesson teaches words in frequency order, one new word per sentence`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())

        val lesson = engine.nextLesson(day1)

        assertEquals(listOf("はい", "これ", "は", "水"), newWords(lesson))
        assertEquals(listOf("s-hai", "s-kore", "s-kore-wa", "s-kore-wa-mizu"), sentenceIds(lesson))
    }

    @Test
    fun `answered sentences are remembered, so the next lesson continues where the learner left off`() {
        val store = InMemoryLearnerStore()
        val firstSession = LearningEngine(content, store)
        firstSession.recordAnswer(SentenceId("s-hai"), Answer.Understood, day1)
        firstSession.recordAnswer(SentenceId("s-kore"), Answer.NotUnderstood, day1)

        val afterRestart = LearningEngine(content, store)
        val lesson = afterRestart.nextLesson(day1.plusSeconds(3_600))

        assertEquals(listOf("は", "水"), newWords(lesson))
    }

    @Test
    fun `a word with no i+1 sentence yet is skipped and later words are still taught`() {
        val engine = LearningEngine(
            FixtureContent(
                words = listOf(word(1, "はい"), word(2, "これ"), word(3, "水")),
                sentences = listOf(sentence("s-hai", "はい"), sentence("s-mizu", "水", null)),
            ),
            InMemoryLearnerStore(),
        )

        assertEquals(listOf("はい", "水"), newWords(engine.nextLesson(day1)))
    }

    @Test
    fun `a lesson teaches at most the configured number of new words`() {
        val engine = LearningEngine(content, InMemoryLearnerStore(), maxNewWordsPerLesson = 2)

        assertEquals(listOf("はい", "これ"), newWords(engine.nextLesson(day1)))
    }

    @Test
    fun `progress counts the words heard in answered sentences out of all course words`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        assertEquals(Progress(wordsHeard = 0, courseWords = 4), engine.progress())

        engine.recordAnswer(SentenceId("s-kore-wa"), Answer.NotUnderstood, day1)

        assertEquals(Progress(wordsHeard = 2, courseWords = 4), engine.progress())
    }
}
