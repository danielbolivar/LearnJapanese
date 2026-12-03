package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GrammarNotesTest {
    private val at = Instant.parse("2026-12-03T09:00:00Z")

    private fun w(id: String, rank: Int, pos: String) =
        Word(WordId(id), rank = rank, lemma = id, reading = id, meanings = mapOf("en" to id), partOfSpeech = pos)

    private val words = listOf(
        w("これ", 1, "代名詞"),
        w("です", 2, "助動詞"),
        w("は", 3, "助詞-係助詞"),
        w("見る", 4, "動詞-非自立可能"),
        w("ます", 5, "助動詞"),
        w("た", 6, "助動詞"),
        w("水", 7, "名詞-普通名詞-一般"),
        w("を", 8, "助詞-格助詞"),
        w("か", 9, "助詞-副助詞"),
        w("高い", 10, "形容詞-一般"),
    )

    private fun s(id: String, vararg ids: String) = sentence(id, ids.map { token(it, it, it) })

    private val content = FixtureContent(
        words,
        listOf(
            s("s1", "これ"),
            s("s2", "これ", "です"),
            s("s3", "これ", "は", "これ", "です"),
            s("s4", "これ", "を", "見る"),
            s("s5", "これ", "を", "見る", "ます"),
            s("s6", "これ", "を", "見る", "ます", "た"),
            s("s7", "水", "を", "見る", "ます", "た", "か"),
            s("s8", "高い", "です"),
        ),
    )

    private val conjugations = Conjugations(content, Dictionary(content))
    private val notes = GrammarNotes(conjugations)

    private fun points(id: String) = notes.pointsIn(content.sentences().first { it.id.value == id })

    @Test
    fun `a sentence with no grammar needs no note`() {
        assertEquals(emptyList(), points("s1"))
    }

    @Test
    fun `the first sentence with grammar also explains how a sentence is built`() {
        assertEquals(listOf(GrammarPoint.WordOrder, GrammarPoint.Copula), points("s2"))
    }

    @Test
    fun `verb endings and particles are found, in teaching order`() {
        assertEquals(
            listOf(GrammarPoint.WordOrder, GrammarPoint.ObjectParticle, GrammarPoint.QuestionParticle, GrammarPoint.Polite, GrammarPoint.Past),
            points("s7"),
        )
    }

    @Test
    fun `desu after an adjective is its polite ending, not the copula`() {
        assertEquals(listOf(GrammarPoint.WordOrder, GrammarPoint.Polite), points("s8"))
    }

    @Test
    fun `each point is explained once, before the first sentence that uses it, two at a time`() {
        val items = listOf("s2", "s3", "s5", "s6").map { id ->
            LessonItem(content.sentences().first { it.id.value == id }, words[0])
        }

        val assigned = notes.assign(items, read = emptySet()).map { it.notes }

        assertEquals(
            listOf(
                listOf(GrammarPoint.WordOrder, GrammarPoint.Copula),
                listOf(GrammarPoint.TopicParticle),
                listOf(GrammarPoint.ObjectParticle, GrammarPoint.Polite),
            ),
            assigned.take(3),
        )
        // The lesson already opened 3 sentences with notes: 〜た waits for a later lesson.
        assertEquals(emptyList(), assigned[3])
    }

    @Test
    fun `notes already read never open a sentence again`() {
        val item = LessonItem(content.sentences().first { it.id.value == "s3" }, words[0])

        val assigned = notes.assign(listOf(item), read = setOf(GrammarPoint.WordOrder, GrammarPoint.Copula, GrammarPoint.TopicParticle))

        assertEquals(emptyList(), assigned.single().notes)
    }

    @Test
    fun `lessons put notes before new grammar and reading them is remembered`() {
        val store = InMemoryLearnerStore()
        val engine = LearningEngine(content, store)

        val first = engine.nextLesson(at).items.first { it.notes.isNotEmpty() }
        engine.recordGrammarNotes(first.notes, at)

        assertTrue(engine.nextLesson(at).items.none { item -> item.notes.any { it in first.notes } })
        assertEquals(first.notes.toSet(), store.grammarNotesRead().map { it.point }.toSet())
    }

    @Test
    fun `the dictionary offers the notes behind a tapped word`() {
        val engine = LearningEngine(content, InMemoryLearnerStore())
        val tokens = content.sentences().first { it.id.value == "s6" }.tokens

        assertEquals(listOf(GrammarPoint.Polite, GrammarPoint.Past), engine.lookUp(tokens, 3)!!.grammar)
        assertEquals(listOf(GrammarPoint.ObjectParticle), engine.lookUp(tokens, 1)!!.grammar)
    }
}
