package io.github.danielbolivar.learnjapanese.engine

/** Where the learner stands with a word of the frequency list. */
enum class WordStatus {
    /** Never heard in an answered sentence. */
    New,

    /** Heard, but not yet a known word. */
    Heard,

    /** A known word (see GLOSSARY.md). */
    Known,
}

/**
 * What the dictionary sheet shows for a tapped token. [status] is null for words outside the frequency list;
 * [form] is the conjugated word the token is part of, null for a plain word.
 */
data class WordLookup(
    val entry: DictionaryEntry,
    val wordId: WordId?,
    val status: WordStatus?,
    val form: ConjugatedForm? = null,
    /** How the token is read in its sentence, when that differs from the entry's reading (人: じん in 日本人). */
    val readingHere: String? = null,
    /** Grammar notes about this word (its endings, or the particle itself) that can be opened from the sheet. */
    val grammar: List<GrammarPoint> = emptyList(),
)

/** Finds the dictionary entry of a token. */
internal class Dictionary(content: ContentSource) {
    private val entries by lazy { content.entries().associateBy { it.id } }
    private val words by lazy { content.words().associateBy { it.id } }

    fun entryFor(token: Token): DictionaryEntry? {
        token.entryId?.let { id -> entries[id]?.let { return it } }
        // Bundles made before the dictionary: course words still show their own reading and meaning.
        val word = token.wordId?.let(words::get) ?: return null
        return DictionaryEntry(
            id = EntryId("word:${word.id.value}"),
            headword = word.lemma,
            reading = word.reading,
            glosses = word.meanings,
            audio = null,
        )
    }
}
