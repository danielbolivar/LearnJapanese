package io.github.danielbolivar.learnjapanese.engine

import kotlin.random.Random

/** How a word is shown in reading practice. */
enum class ReadingScript {
    /** Written in kana; the learner picks what it means. */
    Kana,

    /** Written with its kanji; the learner picks how it is read. */
    Kanji,
}

/**
 * One reading item: a word the learner already knows by ear, shown written. [options] are meanings (for
 * [ReadingScript.Kana], in the app language) or kana readings (for [ReadingScript.Kanji]); the right one is [answer].
 * After the pick the word is said ([audio], when the bundle has it) with its reading and meaning.
 */
data class ReadingItem(
    val word: Word,
    val script: ReadingScript,
    /** What is shown: the kana spelling, or the kanji spelling. */
    val written: String,
    val reading: String,
    /** Meaning per app language code ("es", "en"). */
    val meanings: Map<String, String>,
    val options: List<String>,
    val answer: String,
    val audio: String?,
)

/**
 * Reading practice, for words already known by ear (seeing a word's spelling helps remember its spoken form:
 * Rosenthal & Ehri 2008; Ricketts, Bishop & Nation 2009). Kana first: a word is shown in kana while it is still
 * young, and with its kanji once it is strong ([KANJI_AFTER_DAYS] of memory), so kanji always come on top of a word
 * the learner hears and reads in kana already. Practice only: nothing is recorded.
 */
internal class ReadingPractice(content: ContentSource, private val dictionary: Dictionary) {
    /** Each course word's dictionary entry, through the first token that is that word. */
    private val entries: Map<WordId, DictionaryEntry> by lazy {
        buildMap {
            for (sentence in content.sentences()) for (token in sentence.tokens) {
                val id = token.wordId ?: continue
                if (id !in this) dictionary.entryFor(token)?.let { put(id, it) }
            }
        }
    }

    fun items(memory: Map<WordId, Double?>, words: Map<WordId, Word>, language: String, count: Int, random: Random): List<ReadingItem> {
        val readable = memory.keys.mapNotNull { id -> words[id]?.takeIf { it.isReadable() }?.let { it to entries[id] } }
            .filter { (_, entry) -> entry != null && entry.reading.isNotBlank() }
            .map { (word, entry) -> word to entry!! }
        if (readable.size < OPTIONS) return emptyList()
        val (strongKanji, rest) = readable.partition { (word, entry) ->
            entry.headword.any(::isKanji) && (memory[word.id] ?: 0.0) >= KANJI_AFTER_DAYS
        }
        // Up to half the session is kanji, when there are strong words to read that way.
        val kanji = strongKanji.shuffled(random).take(count / 2)
        val kana = rest.shuffled(random).take(count - kanji.size)
        val kanjiReadings = strongKanji.map { it.second.reading }.distinct()
        val meanings = readable.mapNotNull { (word, entry) -> meaningOf(word, entry, language) }.distinct()
        return (kanji.map { (word, entry) ->
            val wrong = kanjiReadings.filter { it != entry.reading }
                .sortedBy { kotlin.math.abs(it.length - entry.reading.length) }.take(OPTIONS * 2).shuffled(random).take(OPTIONS - 1)
            item(word, entry, ReadingScript.Kanji, entry.headword, entry.reading, wrong, random)
        } + kana.map { (word, entry) ->
            val right = meaningOf(word, entry, language).orEmpty()
            val wrong = meanings.filter { it != right }.shuffled(random).take(OPTIONS - 1)
            item(word, entry, ReadingScript.Kana, entry.kana(), right, wrong, random)
        }).filter { it.options.size == OPTIONS }.shuffled(random)
    }

    private fun item(
        word: Word, entry: DictionaryEntry, script: ReadingScript, written: String, answer: String, wrong: List<String>,
        random: Random,
    ) = ReadingItem(
        word = word,
        script = script,
        written = written,
        reading = entry.reading,
        meanings = entry.glosses.ifEmpty { word.meanings },
        options = (wrong + answer).shuffled(random),
        answer = answer,
        audio = entry.audio,
    )

    private fun meaningOf(word: Word, entry: DictionaryEntry, language: String): String? =
        (entry.glosses[language] ?: word.meanings[language])?.takeIf { it.isNotBlank() }

    companion object {
        const val OPTIONS = 3

        /** A word is read with its kanji once its memory lasts this long (as the native-speed ladder's top step). */
        const val KANJI_AFTER_DAYS = Pace.STEP_2_DAYS
    }
}

/** Particles and endings mean little alone; they are read inside sentences, not as words. */
private fun Word.isReadable(): Boolean = !partOfSpeech.startsWith("助詞") && !partOfSpeech.startsWith("助動詞")

/** The spelling in kana: the headword itself if it has no kanji (keeping katakana), else its reading. */
private fun DictionaryEntry.kana(): String = if (headword.any(::isKanji)) reading else headword
