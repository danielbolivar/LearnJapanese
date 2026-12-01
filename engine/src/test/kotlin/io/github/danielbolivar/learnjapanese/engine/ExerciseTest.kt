package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExerciseTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    private val words = listOf(
        word(1, "は"), word(2, "これ"), word(3, "水"), word(4, "です"), word(5, "お茶"),
        word(6, "本"), word(7, "猫"), word(8, "犬"),
        // Same meaning as 水 in English: never a wrong option for it.
        Word(WordId("ウォーター"), 9, "ウォーター", "うぉーたー", mapOf("en" to "水")),
    )
    private val content = FixtureContent(
        words = words,
        sentences = listOf(
            sentence("s1", "これ", "は", "水", "です", null),
            sentence("s2", "これ", "は", "お茶", "です"),
            sentence("s3", "本", "です"),
            sentence("s4", "猫", "です"),
            sentence("s5", "犬", "です"),
            sentence("s6", "水", "です"),
            sentence("s7", "これ", "は", "水"),
        ),
    )

    private fun engine(store: LearnerStore = InMemoryLearnerStore(), needsProduction: Boolean = false) =
        LearningEngine(content, store, knownNeedsProduction = needsProduction)

    @Test
    fun `a fill the gap has four options, the target among them, and points at the target token`() {
        val exercise = engine().exercise(ExerciseKind.FillGap, SentenceId("s1"), WordId("水"), Random(1))

        assertEquals(EXERCISE_OPTIONS, exercise.options.size)
        assertTrue(exercise.options.any { it.id == WordId("水") })
        assertEquals(EXERCISE_OPTIONS, exercise.options.map { it.id }.toSet().size)
        assertEquals(2, exercise.gap)
        assertTrue(exercise.isRight(words.first { it.lemma == "水" }))
        assertFalse(exercise.isRight(words.first { it.lemma == "猫" }))
    }

    @Test
    fun `wrong options never share the target's meaning and prefer heard words close in rank`() {
        val store = InMemoryLearnerStore()
        val engine = engine(store)
        engine.recordAnswer(SentenceId("s4"), Answer.Understood, day(1)) // 猫, です
        engine.recordAnswer(SentenceId("s5"), Answer.Understood, day(1)) // 犬

        val options = engine.exercise(ExerciseKind.MeaningPick, SentenceId("s6"), WordId("水"), Random(1)).options

        assertFalse(options.any { it.lemma == "ウォーター" })
        assertTrue(options.map { it.lemma }.containsAll(listOf("猫", "犬", "です")))
    }

    @Test
    fun `build it has the sentence's tokens without punctuation plus two wrong tiles`() {
        val exercise = engine().exercise(ExerciseKind.BuildIt, SentenceId("s1"), WordId("水"), Random(1))

        assertEquals(listOf("これ", "は", "水", "です"), exercise.answer)
        assertEquals(exercise.answer.size + BUILD_IT_DISTRACTORS, exercise.tiles.size)
        assertTrue(exercise.tiles.containsAll(exercise.answer))
        assertTrue(exercise.isRight(listOf("これ", "は", "水", "です")))
        assertFalse(exercise.isRight(listOf("は", "これ", "水", "です")))
    }

    @Test
    fun `a wrong exercise brings only its target word back sooner`() {
        val store = InMemoryLearnerStore()
        val engine = engine(store)
        engine.recordAnswer(SentenceId("s7"), Answer.Understood, day(1)) // これ, は, 水
        engine.recordExercise(ExerciseResult(ExerciseKind.FillGap, SentenceId("s7"), WordId("水"), right = false, day(1)))

        // Understood alone, 水 would wait until day 4 like これ and は.
        val reviews = engine.nextLesson(day(3)).items.filter { it.kind == ItemKind.Review }.map { it.word.lemma }

        assertEquals(listOf("水"), reviews)
    }

    @Test
    fun `a right exercise counts as understanding the word in that sentence`() {
        val engine = engine()
        engine.recordExercise(ExerciseResult(ExerciseKind.MeaningPick, SentenceId("s6"), WordId("水"), right = true, day(1)))

        assertEquals(WordStatus.Heard, engine.wordStatus(WordId("水")))
        assertTrue(engine.nextLesson(day(2)).items.none { it.kind == ItemKind.Review })
    }

    /** 水 understood in 3 sentences on 3 days, spread enough for a 21-day memory. */
    private fun understoodThreeTimes(engine: LearningEngine) {
        engine.recordAnswer(SentenceId("s1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s6"), Answer.Understood, day(5))
        engine.recordAnswer(SentenceId("s7"), Answer.Understood, day(20))
    }

    @Test
    fun `with production required, a word is known only after a right productive exercise`() {
        val engine = engine(needsProduction = true)
        understoodThreeTimes(engine)
        assertFalse(WordId("水") in engine.knownWords())

        engine.recordExercise(ExerciseResult(ExerciseKind.FillGap, SentenceId("s1"), WordId("水"), right = true, day(60)))
        assertFalse(WordId("水") in engine.knownWords())

        engine.recordExercise(ExerciseResult(ExerciseKind.BuildIt, SentenceId("s6"), WordId("水"), right = true, day(120)))
        assertTrue(WordId("水") in engine.knownWords())
    }

    @Test
    fun `without production required, the known-word rule is unchanged`() {
        val engine = engine()
        understoodThreeTimes(engine)
        assertTrue(WordId("水") in engine.knownWords())
    }

    @Test
    fun `a meaning check offers three translations and only the heard one is understood`() {
        val check = engine().meaningCheck(SentenceId("s1"), Random(1))

        assertEquals(MEANING_CHECK_OPTIONS, check.options.size)
        assertEquals(MEANING_CHECK_OPTIONS, check.options.map { it.id }.toSet().size)
        assertTrue(check.options.any { it.id == SentenceId("s1") })
        assertEquals(Answer.Understood, check.answerFor(check.options.first { it.id == SentenceId("s1") }))
        assertEquals(Answer.NotUnderstood, check.answerFor(check.options.first { it.id != SentenceId("s1") }))
    }

    @Test
    fun `exercise results survive export and import`() {
        val data = ProgressData(
            answers = listOf(AnswerRecord(SentenceId("s1"), Answer.Understood, day(1))),
            exerciseResults = listOf(ExerciseResult(ExerciseKind.SayIt, SentenceId("s1"), WordId("水"), right = false, day(2))),
        )
        assertEquals(data, ProgressFile.decode(ProgressFile.encode(data)))
    }
}
