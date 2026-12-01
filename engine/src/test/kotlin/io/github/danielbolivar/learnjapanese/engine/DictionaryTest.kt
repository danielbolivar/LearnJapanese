package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DictionaryTest {
    private val day1 = Instant.parse("2026-12-01T09:00:00Z")
    private val day2 = Instant.parse("2026-12-02T09:00:00Z")

    private val mizuEntry = DictionaryEntry(
        id = EntryId("1595910"),
        headword = "水",
        reading = "みず",
        glosses = mapOf("en" to "water; fluid", "es" to "agua"),
        audio = "word-mizu.opus",
    )
    private val gaEntry = DictionaryEntry(
        id = EntryId("2028930"),
        headword = "が",
        reading = "が",
        glosses = mapOf("en" to "(subject marker)", "es" to "(marca el sujeto)"),
        audio = "word-ga.opus",
    )

    private val mizu = Token("水", "みず", WordId("水"), EntryId("1595910"))
    private val ga = Token("が", "が", wordId = null, entryId = EntryId("2028930"))
    private val kore = Token("これ", "これ", WordId("これ"))
    private val period = Token("。", "", wordId = null)

    private val content = object : ContentSource {
        override fun words() = listOf(word(1, "これ"), word(2, "水", reading = "みず"))
        override fun sentences() = listOf(
            Sentence(SentenceId("s-kore"), "これ。", listOf(kore, period), mapOf(), "a", "b"),
            Sentence(SentenceId("s-mizu"), "水が", listOf(mizu, ga), mapOf(), "a", "b"),
            Sentence(SentenceId("s-kore-mizu"), "これ水", listOf(kore, mizu), mapOf(), "a", "b"),
            Sentence(SentenceId("s-kore-2"), "これ", listOf(kore), mapOf(), "a", "b"),
        )
        override fun entries() = listOf(mizuEntry, gaEntry)
    }

    @Test
    fun `a token opens its dictionary entry and the learner's status with the word`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())

        val lookup = engine.lookUp(mizu)!!

        assertEquals(mizuEntry, lookup.entry)
        assertEquals(WordStatus.New, lookup.status)
    }

    @Test
    fun `words outside the frequency list still have an entry, but no status`() {
        val lookup = LearningEngine(content, InMemoryLearnerStore()).lookUp(ga)!!

        assertEquals(gaEntry, lookup.entry)
        assertNull(lookup.status)
    }

    @Test
    fun `a course word without an entry falls back to the word itself, without audio`() {
        val lookup = LearningEngine(content, InMemoryLearnerStore()).lookUp(kore)!!

        assertEquals("これ", lookup.entry.headword)
        assertEquals("これ", lookup.entry.reading)
        assertEquals(mapOf("en" to "これ"), lookup.entry.glosses)
        assertNull(lookup.entry.audio)
    }

    @Test
    fun `punctuation has nothing to look up`() {
        assertNull(LearningEngine(content, InMemoryLearnerStore()).lookUp(period))
    }

    @Test
    fun `a word heard in an answered sentence is heard, whatever the answer`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store)
        engine.recordAnswer(SentenceId("s-mizu"), Answer.NotUnderstood, day1)

        assertEquals(WordStatus.Heard, engine.wordStatus(WordId("水")))
        assertEquals(WordStatus.New, engine.wordStatus(WordId("これ")))
    }

    @Test
    fun `a word that meets the known-word rule shows as known`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        val sentences = listOf("s-kore", "s-kore-mizu", "s-kore-2")
        var day = day1
        for (i in 0 until 9) {
            engine.recordAnswer(SentenceId(sentences[i % 3]), Answer.Understood, day)
            day = day.plus(java.time.Duration.ofDays(3L shl (i / 2)))
        }

        assertEquals(WordId("これ") in engine.knownWords(), true)
        assertEquals(WordStatus.Known, engine.wordStatus(WordId("これ")))
    }

    @Test
    fun `understood once is heard, not known`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        engine.recordAnswer(SentenceId("s-kore"), Answer.Understood, day1)
        engine.recordAnswer(SentenceId("s-kore-mizu"), Answer.Understood, day2)

        assertEquals(WordStatus.Heard, engine.wordStatus(WordId("これ")))
    }
}
