package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class VoicesTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    private fun voiced(id: String, voice: String, vararg lemmas: String) = sentence(id, *lemmas).copy(voice = voice)

    @Test
    fun `a review prefers a sentence in a different voice from the last time`() {
        val content = FixtureContent(
            words = listOf(word(1, "水"), word(2, "です")),
            sentences = listOf(
                voiced("taught", "A", "水", "です"),
                voiced("same-voice", "A", "水", "です"),
                voiced("other-voice", "B", "水", "です"),
            ),
        )
        val engine = LearningEngine(content, InMemoryLearnerStore().also {
            it.append(AnswerRecord(SentenceId("taught"), Answer.Understood, day(1)))
        })

        val review = engine.nextLesson(day(30)).items.first { it.kind == ItemKind.Review }
        assertEquals("other-voice", review.sentence.id.value)
    }

    @Test
    fun `an unheard sentence still comes before a new voice`() {
        val content = FixtureContent(
            words = listOf(word(1, "水"), word(2, "です")),
            sentences = listOf(
                voiced("taught", "A", "水", "です"),
                voiced("unheard-same-voice", "A", "水", "です"),
            ),
        )
        val store = InMemoryLearnerStore()
        store.append(AnswerRecord(SentenceId("taught"), Answer.Understood, day(1)))
        val review = LearningEngine(content, store).nextLesson(day(30)).items.first { it.kind == ItemKind.Review }
        assertEquals("unheard-same-voice", review.sentence.id.value)
    }

    @Test
    fun `a new word's check uses another voice when it can`() {
        val content = FixtureContent(
            words = listOf(word(1, "水")),
            sentences = listOf(voiced("teach", "A", "水"), voiced("same", "A", "水"), voiced("other", "B", "水")),
        )
        val engine = LearningEngine(content, InMemoryLearnerStore(), exerciseKinds = setOf(ExerciseKind.MeaningPick))
        val check = engine.nextLesson(day(1)).items.first { it.kind == ItemKind.Check }
        assertEquals("other", check.sentence.id.value)
    }
}
