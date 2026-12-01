package io.github.danielbolivar.learnjapanese.engine

@JvmInline
value class WordId(val value: String)

@JvmInline
value class SentenceId(val value: String)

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
)

/** One token of a sentence as it is shown on reveal. `wordId` is null for tokens outside the frequency list. */
data class Token(
    val surface: String,
    val reading: String,
    val wordId: WordId?,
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
) {
    val wordIds: Set<WordId> get() = tokens.mapNotNullTo(mutableSetOf()) { it.wordId }
}

/** Read-only port to the content bundle shipped with the app. */
interface ContentSource {
    /** Words of the frequency list, in any order. */
    fun words(): List<Word>

    /** All sentences, in the bundle's order. */
    fun sentences(): List<Sentence>
}
