package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MistakesTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long, minutes: Long = 0): Instant = day1.plus(Duration.ofDays(n - 1)).plus(Duration.ofMinutes(minutes))

    private val content = FixtureContent(
        words = listOf(
            word(1, "は"), word(2, "これ"), word(3, "水"), word(4, "です"), word(5, "お茶"),
            word(6, "本"), word(7, "猫"), word(8, "犬"),
        ),
        sentences = listOf(
            sentence("s1", "これ", "は", "水", "です"),
            sentence("s2", "これ", "は", "お茶", "です"),
            sentence("s3", "本", "です"),
            sentence("s4", "猫", "です"),
            sentence("s5", "犬", "です"),
            sentence("s6", "水", "です"),
            sentence("s7", "これ", "は", "猫", "です"),
        ),
    )

    private val store = InMemoryLearnerStore()
    private val engine = LearningEngine(content, store, exerciseKinds = ExerciseKind.entries.toSet(), mistakesPerLesson = 2)

    private fun hearAll(at: Instant) {
        listOf("s1", "s2", "s3", "s4", "s5").forEach { engine.recordAnswer(SentenceId(it), Answer.Understood, at) }
    }

    private fun wrong(kind: ExerciseKind, sentence: String, word: String, at: Instant) =
        engine.recordExercise(ExerciseResult(kind, SentenceId(sentence), WordId(word), right = false, at = at))

    private fun right(kind: ExerciseKind, sentence: String, word: String, at: Instant) =
        engine.recordExercise(ExerciseResult(kind, SentenceId(sentence), WordId(word), right = true, at = at))

    @Test
    fun `with no mistakes there is nothing to review`() {
        hearAll(day(1))
        assertEquals(emptyList(), engine.mistakes(day(2)))
        assertTrue(engine.nextLesson(day(2)).items.none { it.relive })
    }

    @Test
    fun `a wrong exercise is a mistake to review, the most recent first`() {
        hearAll(day(1))
        wrong(ExerciseKind.FillGap, "s4", "猫", day(2))
        wrong(ExerciseKind.MeaningPick, "s1", "水", day(2, 5))

        assertEquals(listOf("水", "猫"), engine.mistakes(day(2, 10)).map { it.lemma })
    }

    @Test
    fun `a not understood sentence is a mistake on the words it was about`() {
        engine.recordAnswer(SentenceId("s3"), Answer.Understood, day(1)) // 本, です
        engine.recordAnswer(SentenceId("s6"), Answer.NotUnderstood, day(1, 1)) // 水 is new: the focus

        assertEquals(listOf("水"), engine.mistakes(day(1, 2)).map { it.lemma })
    }

    @Test
    fun `a mistake leaves the list after two right answers since`() {
        hearAll(day(1))
        wrong(ExerciseKind.FillGap, "s4", "猫", day(2))
        right(ExerciseKind.FillGap, "s7", "猫", day(2, 5))
        assertEquals(listOf("猫"), engine.mistakes(day(2, 6)).map { it.lemma })

        right(ExerciseKind.MeaningPick, "s4", "猫", day(3))
        assertEquals(emptyList(), engine.mistakes(day(3, 1)))
    }

    @Test
    fun `old mistakes are left to spaced repetition`() {
        hearAll(day(1))
        wrong(ExerciseKind.FillGap, "s4", "猫", day(2))

        assertEquals(emptyList(), engine.mistakes(day(2 + MISTAKE_WINDOW_DAYS + 1)))
    }

    /** The relived items open the lesson; the second tries close it. */
    private fun mistakeItems(at: Instant): Pair<List<LessonItem>, List<LessonItem>> {
        val items = engine.nextLesson(at).items
        val relive = items.takeWhile { it.relive }
        val words = relive.map { it.word.id }.toSet()
        return relive to items.takeLast(relive.size).also { last -> assertTrue(last.all { it.word.id in words }) }
    }

    @Test
    fun `a lesson opens by reliving recent mistakes as they happened and ends by retrieving them again elsewhere`() {
        hearAll(day(1))
        wrong(ExerciseKind.FillGap, "s4", "猫", day(2))
        wrong(ExerciseKind.BuildIt, "s1", "水", day(2, 5))

        val (relive, again) = mistakeItems(day(2, 10))

        // First: the same sentence and the same exercise that went wrong, most recent first.
        assertEquals(listOf("s1" to ExerciseKind.BuildIt, "s4" to ExerciseKind.FillGap), relive.map { it.sentence.id.value to it.exercise })
        assertTrue(relive.all { it.kind == ItemKind.Review })
        // Last: the same words again, in a different sentence they can be heard in.
        assertEquals(listOf("水", "猫"), again.map { it.word.lemma })
        assertTrue(again.all { it.kind == ItemKind.Check })
        assertEquals(listOf("s6", "s7"), again.map { it.sentence.id.value })
        // Recognition mistakes switch kind for variety; production mistakes are produced again.
        assertEquals(listOf(ExerciseKind.BuildIt, ExerciseKind.MeaningPick), again.map { it.exercise })
    }

    @Test
    fun `a sentence misunderstood is heard again with its meaning check, then picked by meaning`() {
        engine.recordAnswer(SentenceId("s3"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s6"), Answer.NotUnderstood, day(1, 1))

        val (relive, again) = mistakeItems(day(1, 2))

        assertEquals(listOf("s6" to null), relive.map { it.sentence.id.value to it.exercise })
        assertEquals(listOf(ExerciseKind.MeaningPick), again.map { it.exercise })
    }

    @Test
    fun `a lesson relives only a couple of mistakes, and a mistaken word isn't also a plain review`() {
        hearAll(day(1))
        listOf("s1" to "水", "s2" to "お茶", "s3" to "本", "s4" to "猫", "s5" to "犬")
            .forEachIndexed { i, (s, w) -> wrong(ExerciseKind.MeaningPick, s, w, day(2, i.toLong())) }

        val items = engine.nextLesson(day(3)).items

        assertEquals(5, engine.mistakes(day(3)).size)
        assertEquals(2, items.count { it.relive })
        val relived = items.filter { it.relive }.map { it.word.id }.toSet()
        assertTrue(items.none { it.kind == ItemKind.Review && !it.relive && it.word.id in relived })
    }

    @Test
    fun `without mistakes in lessons nothing is relived`() {
        hearAll(day(1))
        wrong(ExerciseKind.FillGap, "s4", "猫", day(2))

        assertTrue(LearningEngine(content, store, exerciseKinds = ExerciseKind.entries.toSet()).nextLesson(day(3)).items.none { it.relive })
    }
}
