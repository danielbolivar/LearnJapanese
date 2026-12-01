package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SpacedRepetitionTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    /** Three words; 水 can be heard in several different sentences. */
    private val content = FixtureContent(
        words = listOf(word(1, "はい"), word(2, "水"), word(3, "お茶")),
        sentences = listOf(
            sentence("s-hai", "はい"),
            sentence("s-mizu-1", "水"),
            sentence("s-mizu-2", "はい", "水"),
            sentence("s-mizu-3", "水", "はい"),
            sentence("s-mizu-4", "水", null),
            sentence("s-ocha", "お茶"),
        ),
    )

    private fun reviewed(lesson: Lesson) = lesson.items.filter { it.kind == ItemKind.Review }.map { it.word.lemma }
    private fun newWords(lesson: Lesson) = lesson.newWords.map { it.lemma }

    @Test
    fun `a word understood today is not reviewed tomorrow but comes back a few days later`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-hai"), Answer.Understood, day(1))

        assertEquals(emptyList(), reviewed(engine.nextLesson(day(2))))
        assertEquals(listOf("はい"), reviewed(engine.nextLesson(day(4))))
    }

    @Test
    fun `a word not understood comes back the next day, sooner than an understood one`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-hai"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu-2"), Answer.NotUnderstood, day(1))

        assertEquals(listOf("水"), reviewed(engine.nextLesson(day(2))))
    }

    @Test
    fun `reviews come first and are followed by new words`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-hai"), Answer.NotUnderstood, day(1))

        val lesson = engine.nextLesson(day(2))

        assertEquals(listOf(ItemKind.Review, ItemKind.New, ItemKind.New), lesson.items.map { it.kind })
        assertEquals(listOf("はい"), reviewed(lesson))
        assertEquals(listOf("水", "お茶"), newWords(lesson))
    }

    @Test
    fun `a review uses a different sentence from the one the word was learned in`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-hai"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu-2"), Answer.NotUnderstood, day(1))

        val review = engine.nextLesson(day(2)).items.first { it.word.lemma == "水" }

        assertTrue(review.sentence.id.value != "s-mizu-2", "reused ${review.sentence.id}")
    }

    @Test
    fun `a review sentence never brings in a word the learner has not heard`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.NotUnderstood, day(1))

        val review = engine.nextLesson(day(2)).items.first { it.kind == ItemKind.Review }

        assertEquals("s-mizu-4", review.sentence.id.value)
    }

    @Test
    fun `failing a sentence fails its new word, not the words already heard around it`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-hai"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu-2"), Answer.NotUnderstood, day(1))

        assertEquals(listOf("水"), reviewed(engine.nextLesson(day(2))))
    }

    @Test
    fun `a lesson never has more reviews than allowed and leaves room for new words`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store, maxReviewsPerLesson = 1, maxItemsPerLesson = 2)
        engine.recordAnswer(SentenceId("s-hai"), Answer.NotUnderstood, day(1))
        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.NotUnderstood, day(1))

        val lesson = engine.nextLesson(day(2))

        assertEquals(1, lesson.reviews)
        assertEquals(listOf("お茶"), newWords(lesson))
    }

    @Test
    fun `a word becomes known after being understood in 3 sentences on 3 days with a long enough interval`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu-4"), Answer.Understood, day(4))
        assertFalse(WordId("水") in engine.knownWords())

        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.Understood, day(15))
        assertFalse(WordId("水") in engine.knownWords(), "only 2 different sentences so far")

        engine.recordAnswer(SentenceId("s-mizu-4"), Answer.Understood, day(45))
        assertFalse(WordId("水") in engine.knownWords(), "still only 2 different sentences")

        engine.recordAnswer(SentenceId("s-mizu-2"), Answer.Understood, day(120))
        assertTrue(WordId("水") in engine.knownWords())
    }

    @Test
    fun `three sentences on the same day are not enough to know a word`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        listOf("s-mizu-1", "s-mizu-2", "s-mizu-3", "s-mizu-4").forEachIndexed { i, id ->
            engine.recordAnswer(SentenceId(id), Answer.Understood, day(1).plusSeconds(60L * i))
        }

        assertFalse(WordId("水") in engine.knownWords())
    }

    @Test
    fun `a known word stops being known after failing twice in a row, not after one slip`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu-4"), Answer.Understood, day(4))
        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.Understood, day(15))
        engine.recordAnswer(SentenceId("s-mizu-4"), Answer.Understood, day(50))
        engine.recordAnswer(SentenceId("s-hai"), Answer.Understood, day(50))
        engine.recordAnswer(SentenceId("s-mizu-2"), Answer.Understood, day(130))
        assertTrue(WordId("水") in engine.knownWords())

        engine.recordAnswer(SentenceId("s-mizu-1"), Answer.NotUnderstood, day(400))
        assertTrue(WordId("水") in engine.knownWords())

        engine.recordAnswer(SentenceId("s-mizu-4"), Answer.NotUnderstood, day(401))
        assertFalse(WordId("水") in engine.knownWords())
    }

    @Test
    fun `answers survive a restart and a week of daily lessons keeps bringing words back`() {
        val store = InMemoryLearnerStore()
        for (n in 1L..7L) {
            val engine = LearningEngine(content, store)
            val lesson = engine.nextLesson(day(n))
            lesson.items.forEach { engine.recordAnswer(it.sentence.id, Answer.Understood, day(n).plusSeconds(30)) }
        }

        val engine = LearningEngine(content, store)
        assertEquals(3, engine.progress().wordsHeard)
        assertTrue(engine.nextLesson(day(60)).reviews > 0)
    }
}
