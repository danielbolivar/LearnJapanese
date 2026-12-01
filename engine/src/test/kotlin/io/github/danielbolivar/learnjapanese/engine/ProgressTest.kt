package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProgressTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private fun day(n: Long): Instant = day1.plus(Duration.ofDays(n - 1))

    private fun shared(rank: Int, lemma: String, share: Double) = word(rank, lemma).copy(frequencyShare = share)

    private val content = FixtureContent(
        words = listOf(shared(1, "はい", 0.05), shared(2, "水", 0.02), shared(3, "お茶", 0.01)),
        sentences = listOf(
            sentence("s-hai-1", "はい"),
            sentence("s-hai-2", "はい", null),
            sentence("s-hai-3", null, "はい"),
            sentence("s-mizu", "水"),
            sentence("s-ocha-mizu", "お茶", "水"),
        ),
    )

    /** Understands はい in 3 sentences on days 1, 4, 15 and 45: enough to know it. */
    private fun learnHai(engine: LearningEngine) {
        engine.recordAnswer(SentenceId("s-hai-1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-hai-2"), Answer.Understood, day(4))
        engine.recordAnswer(SentenceId("s-hai-3"), Answer.Understood, day(15))
        engine.recordAnswer(SentenceId("s-hai-1"), Answer.Understood, day(45))
    }

    @Test
    fun `coverage is the sum of the frequency shares of known words, not of words only heard`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        learnHai(engine)
        engine.recordAnswer(SentenceId("s-mizu"), Answer.Understood, day(45))

        val progress = engine.progress()

        assertEquals(1, progress.knownWords)
        assertEquals(2, progress.wordsHeard)
        assertEquals(0.05, progress.coverage, 1e-9)
    }

    @Test
    fun `without frequency shares in the bundle, coverage is estimated from rank and favors frequent words`() {
        val noShares = FixtureContent(content.words().map { it.copy(frequencyShare = 0.0) }, content.sentences())
        val engine = LearningEngine(noShares, InMemoryLearnerStore())
        learnHai(engine)

        val coverage = engine.progress().coverage

        assertTrue(coverage > 0.05 && coverage < 0.2, "coverage $coverage")
    }

    @Test
    fun `the path splits the frequency list into stops and starts at the first stop with an unheard word`() {
        val engine = LearningEngine(content, InMemoryLearnerStore(), maxNewWordsPerLesson = 2)
        assertEquals(0, engine.path().current)
        assertEquals(listOf(listOf("はい", "水"), listOf("お茶")), engine.path().stops.map { s -> s.words.map { it.lemma } })

        engine.recordAnswer(SentenceId("s-hai-1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu"), Answer.Understood, day(1))

        val path = engine.path()
        assertEquals(1, path.current)
        assertTrue(path.stops[0].done)
        assertEquals(1, path.blocks.size)
        assertEquals(1 to 3, path.blocks[0].firstRank to path.blocks[0].lastRank)
    }

    @Test
    fun `when every word is heard there is no current stop`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-hai-1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-ocha-mizu"), Answer.Understood, day(1))

        assertEquals(null, engine.path().current)
    }

    @Test
    fun `the first block holds the 100 most frequent words and the next one 200`() {
        val many = FixtureContent((1..350).map { word(it, "w$it") }, emptyList())
        val blocks = LearningEngine(many, InMemoryLearnerStore()).path().blocks

        assertEquals(listOf(1 to 100, 101 to 300, 301 to 350), blocks.map { it.firstRank to it.lastRank })
    }

    @Test
    fun `any stop can be started, even far ahead, with nothing locked`() {
        val engine = LearningEngine(content, InMemoryLearnerStore(), maxNewWordsPerLesson = 2)

        val lesson = engine.lessonAt(1, day(1))

        assertEquals(listOf("お茶"), lesson.newWords.map { it.lemma })
        assertEquals("s-ocha-mizu", lesson.items.single().sentence.id.value)
    }

    @Test
    fun `starting a stop already done brings its words back as reviews`() {
        val engine = LearningEngine(content, InMemoryLearnerStore(), maxNewWordsPerLesson = 2)
        engine.recordAnswer(SentenceId("s-hai-1"), Answer.Understood, day(1))
        engine.recordAnswer(SentenceId("s-mizu"), Answer.Understood, day(1))

        val lesson = engine.lessonAt(0, day(2))

        assertEquals(listOf(ItemKind.Review, ItemKind.Review), lesson.items.map { it.kind })
        assertTrue(lesson.items.first { it.word.lemma == "はい" }.sentence.id.value != "s-hai-1")
    }
}
