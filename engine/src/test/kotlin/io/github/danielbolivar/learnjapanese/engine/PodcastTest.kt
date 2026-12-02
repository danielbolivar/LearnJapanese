package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PodcastTest {
    private val bogota = ZoneId.of("America/Bogota")
    private val now = Instant.parse("2026-12-01T15:00:00Z")

    /** 20 words, each taught by its own one-word sentence. */
    private val words = (1..20).map { word(it, "w$it") }
    private val sentences = words.map { sentence("s-${it.lemma}", it.lemma) }

    /** An episode of 20 word tokens, one of each word, plus a name and punctuation (which don't count). */
    private val episode = Episode(
        id = EpisodeId("ep01"),
        titles = mapOf("en" to "Test", "es" to "Prueba"),
        lines = words.chunked(5).mapIndexed { i, chunk ->
            EpisodeLine(
                speaker = if (i % 2 == 0) "A" else "B",
                japanese = chunk.joinToString("") { it.lemma },
                tokens = chunk.map { token(it.lemma, it.lemma) } + token("ゆき", "ゆき", null) + token("。", "。", null),
                translations = mapOf("en" to "line $i", "es" to "línea $i"),
                audio = "ep01-$i.opus",
            )
        },
    )

    private val store = InMemoryLearnerStore()
    private val engine = LearningEngine(FixtureContent(words, sentences, listOf(episode)), store)

    private fun hear(count: Int) = words.take(count).forEachIndexed { i, w ->
        engine.recordAnswer(SentenceId("s-${w.lemma}"), Answer.Understood, now.plusSeconds(i.toLong()))
    }

    @Test
    fun `a new learner sees the episode locked with no coverage`() {
        val status = engine.episodes().single()

        assertEquals(0.0, status.coverage)
        assertFalse(status.unlocked)
    }

    @Test
    fun `the episode stays locked below 95 percent of its words`() {
        hear(18) // 18 of 20 = 90%

        val status = engine.episodes().single()

        assertEquals(0.9, status.coverage, 1e-9)
        assertFalse(status.unlocked)
    }

    @Test
    fun `the episode unlocks at exactly 95 percent of its words`() {
        hear(19) // 19 of 20 = 95%; the name and the punctuation don't count

        val status = engine.episodes().single()

        assertEquals(0.95, status.coverage, 1e-9)
        assertTrue(status.unlocked)
    }

    @Test
    fun `placed words count as met`() {
        engine.applyPlacement(wordsPlaced = 20, at = now)

        assertTrue(engine.episodes().single().unlocked)
    }

    @Test
    fun `finishing an episode counts toward the streak`() {
        engine.finishEpisode(now, bogota)

        val today = engine.today(now.plusSeconds(60), bogota)

        assertTrue(today.doneToday)
        assertEquals(1, today.streak)
    }

    @Test
    fun `an episode lists the words in it the learner hasn't met`() {
        hear(19)

        assertEquals(listOf("w20"), engine.episodes().single().newWords.map { it.lemma })
    }

    @Test
    fun `a question's right answer is its first option`() {
        val q = EpisodeQuestion(mapOf("en" to "Who?"), listOf(mapOf("en" to "Yamada"), mapOf("en" to "Tanaka")))
        assertEquals("Yamada", q.right["en"])
    }
}
