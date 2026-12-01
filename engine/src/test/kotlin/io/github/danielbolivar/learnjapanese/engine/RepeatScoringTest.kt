package io.github.danielbolivar.learnjapanese.engine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RepeatScoringTest {
    private val koreWaNaniDesuKa = sentence(
        "kore-wa-nani-desu-ka",
        listOf(
            token("これ", "これ"),
            token("は", "わ"),
            token("何", "なに"),
            token("です", "です"),
            token("か", "か"),
            token("？", "", wordId = null),
        ),
    )
    private val watashiNoHon = sentence(
        "watashi-no-hon",
        listOf(token("私", "わたし"), token("の", "の"), token("本", "ほん"), token("。", "", wordId = null)),
    )
    private val gakkouENiku = sentence(
        "gakkou-e-iku",
        listOf(token("学校", "がっこう"), token("へ", "え"), token("行く", "いく"), token("。", "", wordId = null)),
    )
    private val mizuWoNomu = sentence(
        "mizu-wo-nomu",
        listOf(token("水", "みず"), token("を", "お"), token("飲む", "のむ"), token("。", "", wordId = null)),
    )
    private val koohii = sentence(
        "koohii",
        listOf(token("コーヒー", "こーひー"), token("です", "です"), token("。", "", wordId = null)),
    )
    private val sensei = sentence("sensei", listOf(token("先生", "せんせい"), token("です", "です")))

    private val engine = LearningEngine(
        FixtureContent(
            words = emptyList(),
            sentences = listOf(koreWaNaniDesuKa, watashiNoHon, gakkouENiku, mizuWoNomu, koohii, sensei),
        ),
        InMemoryLearnerStore(),
    )

    private fun score(sentence: Sentence, vararg transcripts: String) =
        engine.scoreRepeat(sentence.id, transcripts.toList())

    @Test
    fun `saying the sentence exactly as written is Good with a full score`() {
        val result = score(watashiNoHon, "私の本")

        assertEquals(RepeatScore(1.0, RepeatVerdict.Good), result)
    }

    @Test
    fun `a transcript in kanji matches the sentence's reading, and so does one in kana`() {
        assertEquals(1.0, score(watashiNoHon, "わたしのほん").score)
        assertEquals(1.0, score(koreWaNaniDesuKa, "これは何ですか").score)
        assertEquals(1.0, score(gakkouENiku, "学校へ行く").score)
    }

    @Test
    fun `a transcript in katakana, full-width or half-width, counts as the same kana`() {
        assertEquals(1.0, score(watashiNoHon, "ワタシノホン").score)
        assertEquals(1.0, score(watashiNoHon, "ﾜﾀｼﾉﾎﾝ").score)
        assertEquals(1.0, score(koohii, "ｺｰﾋｰです").score)
    }

    @Test
    fun `punctuation, spaces and symbols in the transcript are ignored`() {
        assertEquals(1.0, score(koreWaNaniDesuKa, "「これは、何 ですか？」").score)
        assertEquals(1.0, score(watashiNoHon, "私・の・本！！").score)
        assertEquals(1.0, score(watashiNoHon, "私の本。").score)
    }

    @Test
    fun `long vowels count as the same however they are spelled`() {
        assertEquals(1.0, score(koohii, "こおひいです").score)
        assertEquals(1.0, score(koohii, "コーヒーです").score)
        assertEquals(1.0, score(gakkouENiku, "がっこおえいく").score)
        assertEquals(1.0, score(gakkouENiku, "ガッコーへ行く").score)
        assertEquals(1.0, score(sensei, "せんせえです").score)
        assertEquals(1.0, score(sensei, "センセーです").score)
    }

    @Test
    fun `particles count as the same whether written as spelled or as pronounced`() {
        assertEquals(1.0, score(koreWaNaniDesuKa, "これわなにですか").score)
        assertEquals(1.0, score(gakkouENiku, "学校え行く").score)
        assertEquals(1.0, score(gakkouENiku, "がっこうへいく").score)
        assertEquals(1.0, score(mizuWoNomu, "水を飲む").score)
        assertEquals(1.0, score(mizuWoNomu, "みずおのむ").score)
    }

    @Test
    fun `readings come from any word in the content, not only from the expected sentence`() {
        // The expected sentence is written in kana; 水 is only known from another sentence and 東京 only from the
        // frequency list.
        val tokyoNoMizu = sentence(
            "tokyo-no-mizu",
            listOf(token("とうきょう", "とうきょう"), token("の", "の"), token("みず", "みず")),
        )
        val engine = LearningEngine(
            FixtureContent(listOf(word(1, "東京", reading = "とうきょう")), listOf(tokyoNoMizu, mizuWoNomu)),
            InMemoryLearnerStore(),
        )

        assertEquals(1.0, engine.scoreRepeat(tokyoNoMizu.id, listOf("東京の水")).score)
    }

    @Test
    fun `getting one or two kana wrong in a short sentence is Close`() {
        assertEquals(RepeatVerdict.Close, score(watashiNoHon, "わたしのほか").verdict)
        assertEquals(RepeatVerdict.Close, score(koreWaNaniDesuKa, "これはなんでか").verdict)
    }

    @Test
    fun `a single slip in a longer sentence is still Good, but not a full score`() {
        val result = score(koreWaNaniDesuKa, "これはなにですが")

        assertEquals(RepeatVerdict.Good, result.verdict)
        assertTrue(result.score < 1.0)
    }

    @Test
    fun `saying something else is Try again`() {
        val result = score(watashiNoHon, "すみません")

        assertEquals(RepeatVerdict.TryAgain, result.verdict)
        assertTrue(result.score < 0.6)
    }

    @Test
    fun `kanji the content has no reading for count as mismatches`() {
        // 猫 stands for one wrong character instead of ほん: two kana off out of six.
        assertEquals(RepeatVerdict.Close, score(watashiNoHon, "私の猫").verdict)
    }

    @Test
    fun `an empty transcript, or none at all, is Try again with a zero score`() {
        assertEquals(RepeatScore(0.0, RepeatVerdict.TryAgain), score(watashiNoHon, ""))
        assertEquals(RepeatScore(0.0, RepeatVerdict.TryAgain), score(watashiNoHon, "。、 "))
        assertEquals(RepeatScore(0.0, RepeatVerdict.TryAgain), score(watashiNoHon))
    }

    @Test
    fun `the best of the recognizer's alternatives is the one that counts`() {
        val result = score(watashiNoHon, "すみません", "私の本", "わたしのほか")

        assertEquals(RepeatScore(1.0, RepeatVerdict.Good), result)
    }

    @Test
    fun `the score is the share of the sentence said right`() {
        // わたしのほん has six kana and one of them is wrong.
        assertEquals(5.0 / 6.0, score(watashiNoHon, "わたしのほか").score, absoluteTolerance = 1e-9)
    }
}
