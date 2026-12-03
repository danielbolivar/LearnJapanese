package io.github.danielbolivar.learnjapanese.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ConjugationTest {
    private fun w(id: String, lemma: String, pos: String) =
        Word(WordId(id), rank = 1, lemma = lemma, reading = lemma, meanings = mapOf("en" to lemma), partOfSpeech = pos)

    private val words = listOf(
        w("見る", "見る", "動詞-非自立可能"),
        w("ます", "ます", "助動詞"),
        w("た", "た", "助動詞"),
        w("ず", "ません", "助動詞"),
        w("です", "です", "助動詞"),
        w("て", "て", "助詞-接続助詞"),
        w("下さる", "ください", "動詞-非自立可能"),
        w("居る", "いる", "動詞-非自立可能"),
        w("か", "か", "助詞-副助詞"),
        w("これ", "これ", "代名詞"),
        w("勉強", "勉強", "名詞-普通名詞-サ変可能"),
        w("為る", "する", "動詞-非自立可能"),
        w("高い", "高い", "形容詞-一般"),
        w("無い", "ない", "形容詞-非自立可能"),
        w("行く", "行く", "動詞-非自立可能"),
    )
    private val entries = listOf(
        DictionaryEntry(EntryId("mi"), "見る", "みる", mapOf("en" to "to see"), null),
        DictionaryEntry(EntryId("su"), "する", "する", mapOf("en" to "to do"), null),
    )
    private val content = object : ContentSource {
        override fun words() = words
        override fun sentences() = emptyList<Sentence>()
        override fun entries() = entries
        override fun formMeanings() = listOf(FormMeaning("見ました", WordId("見る"), mapOf("es" to "vi, miré", "en" to "saw")))
    }
    private val engine = LearningEngine(content, InMemoryLearnerStore())

    private fun t(surface: String, reading: String, id: String?, entry: String? = null) =
        Token(surface, reading, id?.let(::WordId), entry?.let(::EntryId))

    private val mi = t("見", "み", "見る", "mi")

    @Test
    fun `tapping the stem of a conjugated verb shows the whole word and what each piece adds`() {
        val tokens = listOf(t("これ", "これ", "これ"), mi, t("まし", "まし", "ます"), t("た", "た", "た"), t("か", "か", "か"))

        val lookup = engine.lookUp(tokens, 1)!!

        assertEquals("見る", lookup.entry.headword)
        assertEquals(
            ConjugatedForm(
                "見ました", "みました", "見る", listOf(Inflection.Polite, Inflection.Past), mapOf("es" to "vi, miré", "en" to "saw"),
                dictionaryMeanings = mapOf("en" to "to see"), dictionaryReading = "みる",
            ),
            lookup.form,
        )
    }

    @Test
    fun `tapping an ending shows the same conjugated word`() {
        val tokens = listOf(mi, t("まし", "まし", "ます"), t("た", "た", "た"))

        assertEquals("見ました", engine.lookUp(tokens, 2)!!.form!!.surface)
    }

    @Test
    fun `tapping an ending still says what the verb means, not the ending`() {
        val tokens = listOf(mi, t("まし", "まし", "ます"), t("た", "た", "た"))

        assertEquals(mapOf("en" to "to see"), engine.lookUp(tokens, 1)!!.form!!.dictionaryMeanings)
    }

    @Test
    fun `a lesson word is shown as it was heard when it is conjugated`() {
        fun sentence(vararg tokens: Token) = Sentence(SentenceId("s"), tokens.joinToString("") { it.surface }, tokens.toList(), emptyMap(), "a", "b")

        assertEquals("見ました", engine.formOf(sentence(t("これ", "これ", "これ"), mi, t("まし", "まし", "ます"), t("た", "た", "た")), WordId("見る"))!!.surface)
        assertNull(engine.formOf(sentence(t("見る", "みる", "見る", "mi")), WordId("見る")))
        // An ending taught as a word is not shown as the verb it ends.
        assertNull(engine.formOf(sentence(mi, t("まし", "まし", "ます"), t("た", "た", "た")), WordId("ます")))
    }

    @Test
    fun `te followed by a helper verb is named by the helper`() {
        val tokens = listOf(mi, t("て", "て", "て"), t("ください", "ください", "下さる"))

        assertEquals(listOf(Inflection.Request), engine.lookUp(tokens, 0)!!.form!!.inflections)
    }

    @Test
    fun `a te form alone links to what follows`() {
        val tokens = listOf(mi, t("て", "て", "て"), t("い", "い", "居る"), t("ます", "ます", "ます"))

        val form = engine.lookUp(tokens, 0)!!.form!!

        assertEquals("見ています", form.surface)
        assertEquals(listOf(Inflection.Ongoing, Inflection.Polite), form.inflections)
    }

    @Test
    fun `polite negative past keeps each meaning once`() {
        val tokens = listOf(mi, t("ませ", "ませ", "ます"), t("ん", "ん", "ず"), t("でし", "でし", "です"), t("た", "た", "た"))

        assertEquals(
            listOf(Inflection.Polite, Inflection.Negative, Inflection.Past),
            engine.lookUp(tokens, 0)!!.form!!.inflections,
        )
    }

    @Test
    fun `a noun that takes suru belongs to the verb`() {
        val tokens = listOf(t("勉強", "べんきょう", "勉強"), t("し", "し", "為る", "su"), t("ます", "ます", "ます"))

        val form = engine.lookUp(tokens, 1)!!.form!!

        assertEquals("勉強します", form.surface)
        assertEquals("勉強する", form.dictionaryForm)
    }

    @Test
    fun `tari ra is conditional, not past`() {
        val tokens = listOf(t("行っ", "いっ", "行く"), t("たら", "たら", "た"))

        assertEquals(listOf(Inflection.Conditional), engine.lookUp(tokens, 0)!!.form!!.inflections)
    }

    @Test
    fun `an adjective with nai is negative`() {
        val tokens = listOf(t("高く", "たかく", "高い"), t("ない", "ない", "無い"))

        val form = engine.lookUp(tokens, 0)!!.form!!

        assertEquals("高くない", form.surface)
        assertEquals("高い", form.dictionaryForm)
        assertEquals(listOf(Inflection.Negative), form.inflections)
    }

    @Test
    fun `a word in its dictionary form or outside a verb has no conjugated form`() {
        val plain = listOf(t("見る", "みる", "見る", "mi"), t("か", "か", "か"))

        assertNull(engine.lookUp(plain, 0)!!.form)
        assertNull(engine.lookUp(plain, 1)!!.form)
    }

    @Test
    fun `a conjugated form carries what it means as a whole`() {
        val tokens = listOf(mi, t("まし", "まし", "ます"), t("た", "た", "た"))

        assertEquals(mapOf("es" to "vi, miré", "en" to "saw"), engine.lookUp(tokens, 0)!!.form!!.meanings)
    }

    @Test
    fun `a token read differently from its entry says how it is read here`() {
        val tokens = listOf(t("日本", "にほん", null), t("見る", "けん", "見る", "mi"))

        assertEquals("けん", engine.lookUp(tokens, 1)!!.readingHere)
        assertNull(engine.lookUp(listOf(t("見る", "みる", "見る", "mi")), 0)!!.readingHere)
    }
}
