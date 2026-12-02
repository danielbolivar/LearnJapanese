package io.github.danielbolivar.learnjapanese.engine

@JvmInline
value class WordId(val value: String)

@JvmInline
value class SentenceId(val value: String)

@JvmInline
value class EntryId(val value: String)

/** An entry in the frequency list. `rank` 1 is the most frequent word of spoken Japanese. */
data class Word(
    val id: WordId,
    val rank: Int,
    val lemma: String,
    val reading: String,
    /** Meaning per app language code ("es", "en"). */
    val meanings: Map<String, String>,
    /** Share of all spoken Japanese tokens that are this word (0 to 1); 0 when the bundle doesn't say. */
    val frequencyShare: Double = 0.0,
    /** UniDic part of speech (e.g. 名詞-普通名詞-一般); empty when the bundle doesn't say. */
    val partOfSpeech: String = "",
) {
    /**
     * The word's broad class (名詞, 動詞, 形容詞, 助詞…): the first part of [partOfSpeech], or a guess from its
     * shape when the bundle has none.
     */
    val wordClass: String
        get() = partOfSpeech.substringBefore('-').ifEmpty { guessClass(lemma) }
}

/** A rough class from the spelling, for bundles without parts of speech. */
private fun guessClass(lemma: String): String {
    val hasKanji = lemma.any { it in '一'..'鿿' }
    val allKana = lemma.all { it in 'ぁ'..'ゖ' }
    return when {
        allKana && lemma.length <= 2 -> "助詞"
        hasKanji && lemma.last() == 'い' -> "形容詞"
        hasKanji && lemma.last() in "うくぐすつぬぶむる" -> "動詞"
        else -> "名詞"
    }
}

/**
 * One token of a sentence as it is shown on reveal. `wordId` is null for tokens outside the frequency list;
 * `entryId` is its dictionary entry, null only for punctuation (and in bundles made before the dictionary).
 */
data class Token(
    val surface: String,
    val reading: String,
    val wordId: WordId?,
    val entryId: EntryId? = null,
)

/** A dictionary entry (JMdict, with Spanish glosses from JMdict or AI-filled). */
data class DictionaryEntry(
    val id: EntryId,
    /** The spelling shown to the learner. */
    val headword: String,
    /** Reading in kana. */
    val reading: String,
    /** Meaning per app language code ("es", "en"). */
    val glosses: Map<String, String>,
    /** Audio file name inside the content bundle: the word said on its own. Null if the bundle has none. */
    val audio: String?,
)

data class Sentence(
    val id: SentenceId,
    val japanese: String,
    val tokens: List<Token>,
    /** Translation per app language code ("es", "en"). */
    val translations: Map<String, String>,
    /** Audio file name inside the content bundle: the sentence at learner pace. */
    val audio: String,
    /** The same sentence said slowly, word group by word group, with pauses in between. */
    val slowAudio: String,
    /** Who says it (a voice name); empty when the bundle doesn't say. */
    val voice: String = "",
    /**
     * Pitch accent as the voice says it: accent phrases separated by spaces, each mora followed by H (high) or L
     * (low), e.g. "わLたHしHのH ほHんL". Empty in bundles made before pitch lines. Read it with [pitchPhrases].
     */
    val pitch: String = "",
) {
    val wordIds: Set<WordId> get() = tokens.mapNotNullTo(mutableSetOf()) { it.wordId }

    /** The pitch line: accent phrases, each a list of morae, high or low. Empty when the bundle has none. */
    fun pitchPhrases(): List<List<PitchMora>> =
        pitch.split(' ').filter { it.isNotEmpty() }.map { phrase ->
            Regex("([^HL]+)([HL])").findAll(phrase).map { PitchMora(it.groupValues[1], it.groupValues[2] == "H") }.toList()
        }
}

/** One mora of a pitch line: its kana and whether it is said high. */
data class PitchMora(val kana: String, val high: Boolean)

/** Read-only port to the content bundle shipped with the app. */
interface ContentSource {
    /** Words of the frequency list, in any order. */
    fun words(): List<Word>

    /** All sentences, in the bundle's order. */
    fun sentences(): List<Sentence>

    /** Dictionary entries the tokens point to. Empty for bundles made before the dictionary. */
    fun entries(): List<DictionaryEntry> = emptyList()

    /** Podcast episodes, easiest first. Empty for bundles made before podcast mode. */
    fun episodes(): List<Episode> = emptyList()

    /** What each conjugated form of the course means (見ました: "vi, miré"). Empty for older bundles. */
    fun formMeanings(): List<FormMeaning> = emptyList()
}

/**
 * The meaning of a conjugated form as a whole: [surface] as written in sentences (勉強しました), [wordId] the
 * verb or adjective it conjugates (為る), [meanings] per app language code.
 */
data class FormMeaning(
    val surface: String,
    val wordId: WordId,
    val meanings: Map<String, String>,
)
