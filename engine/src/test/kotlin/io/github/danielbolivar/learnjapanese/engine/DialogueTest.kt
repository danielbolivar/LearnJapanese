package io.github.danielbolivar.learnjapanese.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DialogueTest {
    private val words = listOf(word(1, "水"), word(2, "を"), word(3, "下さい"))
    private val mine = EpisodeLine(
        speaker = Episode.LEARNER,
        japanese = "水をください。",
        tokens = listOf(token("水", "みず"), token("を", "お", "を"), token("ください", "ください", "下さい"), token("。", "", null)),
        translations = mapOf("en" to "Water, please.", "es" to "Agua, por favor."),
        audio = "d01-02.opus",
    )
    private val dialogue = Episode(
        id = EpisodeId("d01"),
        titles = mapOf("en" to "Water", "es" to "Agua"),
        lines = listOf(
            EpisodeLine("A", "水？", listOf(token("水", "みず"), token("？", "", null)), mapOf("en" to "Water?"), "d01-01.opus"),
            mine,
        ),
        dialogue = true,
    )
    private val engine = LearningEngine(FixtureContent(words, words.map { sentence("s-${it.lemma}", it.lemma) }, listOf(dialogue)),
        InMemoryLearnerStore())

    @Test
    fun `saying the learner's line is scored like Repeat`() {
        assertEquals(RepeatVerdict.Good, engine.scoreDialogueLine(mine, listOf("水をください")).verdict)
        assertEquals(RepeatVerdict.Good, engine.scoreDialogueLine(mine, listOf("みずをください")).verdict)
        assertEquals(RepeatVerdict.TryAgain, engine.scoreDialogueLine(mine, listOf("こんにちは")).verdict)
    }

    @Test
    fun `a mini dialogue is listed with the episodes and opens the same way`() {
        val status = engine.episodes().single()

        assertTrue(status.episode.dialogue)
        assertEquals(0.0, status.coverage)
    }
}
