package io.github.danielbolivar.learnjapanese.engine

import java.text.Normalizer

/** How close a Repeat attempt was, as the learner sees it. */
enum class RepeatVerdict { Good, Close, TryAgain }

/** [score] is the share of the sentence said right, from 0 (nothing) to 1 (all of it). */
data class RepeatScore(val score: Double, val verdict: RepeatVerdict)

/**
 * Scores a Repeat attempt: compares what the speech recognizer heard with the sentence the learner tried to say.
 *
 * Both sides are reduced to hiragana and compared by normalized edit distance. The recognizer writes in ordinary
 * orthography (kanji, katakana, punctuation, full- or half-width), so kanji in the transcript are turned into their
 * reading with a surface → reading map built from every token and word in the content; kanji it has no reading for
 * stay as they are and count as mismatches. Long vowels and the particles は/へ/を compare equal however they are
 * spelled.
 */
class RepeatScorer(content: ContentSource) {
    private val readings: Map<String, String> = buildMap {
        // Sentence tokens first: they carry the reading the word has in context. Frequency-list lemmas fill gaps.
        for (sentence in content.sentences()) for (token in sentence.tokens) putReading(token.surface, token.reading)
        for (word in content.words()) putReading(word.lemma, word.reading)
    }

    /** Scores the best of the recognizer's [transcripts] (its alternatives, in any order) against [expected]. */
    fun score(expected: Sentence, transcripts: List<String>): RepeatScore {
        val target = normalize(expected.reading())
        // The expected sentence's own tokens know the reading each kanji has here (何 is なに, not なん).
        val inContext = readings + buildMap { for (token in expected.tokens) putReading(token.surface, token.reading) }
        val best = transcripts.maxOfOrNull { similarity(target, normalize(toReading(nfkc(it), inContext))) } ?: 0.0
        return RepeatScore(best, verdictFor(best))
    }

    companion object {
        /** Scores at or above this are Good. */
        const val GOOD_THRESHOLD = 0.85

        /** Scores at or above this, and below [GOOD_THRESHOLD], are Close. Anything lower is Try again. */
        const val CLOSE_THRESHOLD = 0.6

        private fun verdictFor(score: Double) = when {
            score >= GOOD_THRESHOLD -> RepeatVerdict.Good
            score >= CLOSE_THRESHOLD -> RepeatVerdict.Close
            else -> RepeatVerdict.TryAgain
        }
    }
}

/** Only surfaces with kanji need a reading: kana already sound as written (up to the particle rule). */
private fun MutableMap<String, String>.putReading(surface: String, reading: String) {
    val key = nfkc(surface)
    if (reading.isNotBlank() && key.any(::isKanji)) putIfAbsent(key, reading)
}

/** The sentence as said, from its tokens' readings; tokens without a reading (punctuation) keep their surface. */
private fun Sentence.reading(): String = tokens.joinToString("") { it.reading.ifBlank { it.surface } }

private fun nfkc(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFKC)

/** Replaces known surfaces with their reading, longest match first; everything else is copied as is. */
private fun toReading(text: String, readings: Map<String, String>): String {
    val longest = readings.keys.maxOfOrNull { it.length } ?: 0
    val out = StringBuilder()
    var i = 0
    while (i < text.length) {
        val match = (minOf(longest, text.length - i) downTo 1)
            .firstNotNullOfOrNull { length -> readings[text.substring(i, i + length)]?.let { length to it } }
        if (match == null) {
            out.append(text[i])
            i++
        } else {
            out.append(match.second)
            i += match.first
        }
    }
    return out.toString()
}

/**
 * Reduces text to comparable hiragana: drops punctuation, spaces and symbols, turns katakana into hiragana, writes
 * the particles は/へ/を as pronounced (わ/え/お) and spells every long vowel with its plain vowel kana.
 * Applied the same way to both sides, so over-matching (はな → わな) is harmless.
 */
private fun normalize(text: String): String {
    val kana = nfkc(text)
        .filter { it.isLetterOrDigit() }
        .map(::toHiragana)
        .map { particleAsSaid[it] ?: it }
    val out = StringBuilder()
    for (c in kana) {
        val previousVowel = out.lastOrNull()?.let(::vowelOf)
        val spelled = when {
            c == 'ー' -> previousVowel // a ー after ん, っ or nothing has no vowel to lengthen: dropped
            c == 'う' && previousVowel == 'お' -> 'お' // おう → おお
            c == 'い' && previousVowel == 'え' -> 'え' // えい → ええ
            else -> c
        }
        if (spelled != null) out.append(spelled)
    }
    return out.toString()
}

private val particleAsSaid = mapOf('は' to 'わ', 'へ' to 'え', 'を' to 'お')

private fun toHiragana(c: Char): Char = if (c in 'ァ'..'ヶ') c - 0x60 else c

internal fun isKanji(c: Char): Boolean =
    Character.UnicodeScript.of(c.code) == Character.UnicodeScript.HAN

private val vowelRows: Map<Char, String> = mapOf(
    'あ' to "あぁかがさざただなはばぱまやゃらわゎ",
    'い' to "いぃきぎしじちぢにひびぴみり",
    'う' to "うぅゔくぐすずつづぬふぶぷむゆゅる",
    'え' to "えぇけげせぜてでねへべぺめれ",
    'お' to "おぉこごそぞとどのほぼぽもよょろを",
)

private val vowelByKana: Map<Char, Char> =
    vowelRows.flatMap { (vowel, row) -> row.map { it to vowel } }.toMap()

/** The vowel a hiragana ends in, or null for ん, っ and anything that isn't kana. */
private fun vowelOf(c: Char): Char? = vowelByKana[c]

/** 1 minus the edit distance relative to the longer string; 0 when the attempt is empty. */
private fun similarity(expected: String, attempt: String): Double {
    if (attempt.isEmpty() || expected.isEmpty()) return 0.0
    return 1.0 - levenshtein(expected, attempt).toDouble() / maxOf(expected.length, attempt.length)
}

private fun levenshtein(a: String, b: String): Int {
    var previous = IntArray(b.length + 1) { it }
    for (i in a.indices) {
        val current = IntArray(b.length + 1)
        current[0] = i + 1
        for (j in b.indices) {
            val substitution = previous[j] + if (a[i] == b[j]) 0 else 1
            current[j + 1] = minOf(substitution, previous[j + 1] + 1, current[j] + 1)
        }
        previous = current
    }
    return previous[b.length]
}
