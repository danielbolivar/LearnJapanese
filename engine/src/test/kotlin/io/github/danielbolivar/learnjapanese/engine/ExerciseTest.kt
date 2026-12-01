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
    fun `wrong options never share the target's meaning and are heard words of the same class`() {
        val store = InMemoryLearnerStore()
        val engine = engine(store)
        engine.recordAnswer(SentenceId("s4"), Answer.Understood, day(1)) // 猫, です
        engine.recordAnswer(SentenceId("s5"), Answer.Understood, day(1)) // 犬

        val options = engine.exercise(ExerciseKind.MeaningPick, SentenceId("s6"), WordId("水"), Random(1)).options

        assertFalse(options.any { it.lemma == "ウォーター" })
        // です is heard and close in rank, but it isn't a noun: picking it would be a giveaway.
        assertFalse(options.any { it.lemma == "です" })
        assertTrue(options.map { it.lemma }.containsAll(listOf("猫", "犬")))
    }

    @Test
    fun `options follow the bundle's parts of speech, a verb among verbs`() {
        fun w(rank: Int, lemma: String, pos: String) =
            Word(WordId(lemma), rank, lemma, lemma, mapOf("en" to lemma), partOfSpeech = pos)
        val verbs = FixtureContent(
            words = listOf(
                w(1, "が", "助詞-格助詞"), w(2, "行く", "動詞-非自立可能"), w(3, "人", "名詞-普通名詞-一般"),
                w(4, "見る", "動詞-非自立可能"), w(5, "とても", "副詞"), w(6, "食べる", "動詞-一般"),
                w(7, "大きい", "形容詞-一般"), w(8, "飲む", "動詞-一般"), w(9, "猫", "名詞-普通名詞-一般"),
            ),
            sentences = listOf(sentence("v", "人", "が", "行く")),
        )
        val options = LearningEngine(verbs, InMemoryLearnerStore())
            .exercise(ExerciseKind.FillGap, SentenceId("v"), WordId("行く"), Random(3)).options

        assertEquals(setOf("行く", "見る", "食べる", "飲む"), options.map { it.lemma }.toSet())
    }

    @Test
    fun `a meaning check offers translations of sentences that sound alike`() {
        val check = engine().meaningCheck(SentenceId("s7"), Random(2)) // これは水
        val wrong = check.options.filter { it.id != SentenceId("s7") }

        // Both wrong options share words with これは水 (s1 これは水です…, s2 これはお茶です, s6 水です).
        assertTrue(wrong.all { (it.wordIds intersect setOf(WordId("これ"), WordId("は"), WordId("水"))).isNotEmpty() })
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

class LessonMixTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    private val content = FixtureContent(
        words = listOf(word(1, "は"), word(2, "これ"), word(3, "水"), word(4, "です"), word(5, "本"), word(6, "猫")),
        sentences = listOf(
            sentence("s-ha", "は"),
            sentence("s-kore", "これ", "は"),
            sentence("s-mizu", "これ", "は", "水"),
            sentence("s-desu", "水", "です"),
            sentence("s-hon", "本", "です"),
            sentence("s-neko", "猫", "です"),
            sentence("s-hon-2", "これ", "は", "本", "です"),
        ),
    )
    private val easy = setOf(ExerciseKind.MeaningPick, ExerciseKind.FillGap)

    @Test
    fun `without exercises a lesson is unchanged`() {
        val lesson = LearningEngine(content, InMemoryLearnerStore()).nextLesson(day1)
        assertTrue(lesson.items.all { it.exercise == null && it.kind == ItemKind.New })
    }

    @Test
    fun `each new word is checked again three items after it is taught`() {
        val lesson = LearningEngine(content, InMemoryLearnerStore(), exerciseKinds = easy).nextLesson(day1)
        val kinds = lesson.items.map { it.kind }
        val firstNew = lesson.items.first { it.kind == ItemKind.New }
        val check = lesson.items.first { it.kind == ItemKind.Check && it.word.id == firstNew.word.id }

        assertEquals(lesson.items.count { it.kind == ItemKind.New }, kinds.count { it == ItemKind.Check })
        assertEquals(lesson.items.indexOf(firstNew) + 4, lesson.items.indexOf(check))
        assertTrue(lesson.items.filter { it.kind == ItemKind.Check }.all { it.exercise in easy })
        assertTrue(lesson.items.filter { it.kind == ItemKind.New }.all { it.exercise == null })
    }

    @Test
    fun `a check never uses a word taught later in the lesson`() {
        val lesson = LearningEngine(content, InMemoryLearnerStore(), exerciseKinds = easy).nextLesson(day1)
        val order = lesson.items.filter { it.kind == ItemKind.New }.map { it.word.id }
        lesson.items.filter { it.kind == ItemKind.Check }.forEach { check ->
            val taught = order.take(order.indexOf(check.word.id) + 1).toSet()
            assertTrue(taught.containsAll(check.sentence.wordIds), "${check.sentence.id} in check of ${check.word.lemma}")
        }
    }

    @Test
    fun `a failed word is reviewed with the easiest exercise, and repeats skip checks`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store, exerciseKinds = ExerciseKind.entries.toSet())
        engine.recordAnswer(SentenceId("s-kore"), Answer.Understood, day(1))
        engine.recordExercise(ExerciseResult(ExerciseKind.FillGap, SentenceId("s-kore"), WordId("これ"), right = false, day(2)))

        val lesson = engine.nextLesson(day(4))
        val review = lesson.items.first { it.kind == ItemKind.Review && it.word.lemma == "これ" }

        assertEquals(ExerciseKind.MeaningPick, review.exercise)
        assertTrue(lesson.repeats.none { s -> lesson.items.any { it.kind == ItemKind.Check && it.sentence == s } && lesson.items.none { it.kind != ItemKind.Check && it.sentence == s } })
    }

    @Test
    fun `a strong word is reviewed by producing it, or the hardest exercise the app offers`() {
        val store = InMemoryLearnerStore()
        listOf(1L, 4L, 12L, 35L).forEach { store.append(AnswerRecord(SentenceId("s-kore"), Answer.Understood, day(it))) }

        val all = LearningEngine(content, store, exerciseKinds = ExerciseKind.entries.toSet()).nextLesson(day(200))
        val easyOnly = LearningEngine(content, store, exerciseKinds = easy).nextLesson(day(200))

        assertEquals(ExerciseKind.SayIt, all.items.first { it.kind == ItemKind.Review }.exercise)
        assertEquals(ExerciseKind.FillGap, easyOnly.items.first { it.kind == ItemKind.Review }.exercise)
    }
}
