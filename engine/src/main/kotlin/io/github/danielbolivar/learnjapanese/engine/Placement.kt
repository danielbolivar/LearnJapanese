package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant

/**
 * The placement test: about 2 minutes of audio that finds where a learner starts on the path.
 *
 * It is a binary search over the path. Each step plays [PROBES_PER_STEP] sentences that teach words just
 * before the middle of the range still in doubt; if the learner understands all of them, everything up to
 * the middle counts as known, otherwise the search moves below it. It stops when the range is one lesson
 * wide or after [MAX_PROBES] sentences. [wordsPlaced] is how many path words the learner starts with.
 */
class PlacementTest internal constructor(
    private val path: List<Word>,
    private val sentenceFor: (Word) -> Sentence?,
    private val block: Int,
) {
    private var low = 0
    private var high = path.size
    private val pending = ArrayDeque<Sentence>()
    private var allUnderstood = true
    private var asked = 0

    /** How many words of the path the learner already understands, as far as the test can tell. */
    val wordsPlaced: Int get() = low

    val finished: Boolean get() = pending.isEmpty() && !startStep()

    /** The next sentence to play, or null when the test is over. */
    fun next(): Sentence? = if (finished) null else pending.first()

    fun answer(understood: Boolean) {
        check(pending.isNotEmpty()) { "No sentence is waiting for an answer" }
        pending.removeFirst()
        asked++
        if (!understood) allUnderstood = false
        if (pending.isEmpty()) {
            val middle = middle()
            if (allUnderstood) low = middle else high = middle - 1
        }
    }

    private fun middle(): Int = maxOf(low + 1, (low + high + 1) / 2)

    /** Queues the sentences of the next step; false when the search is narrow enough or out of time. */
    private fun startStep(): Boolean {
        if (pending.isNotEmpty()) return true
        if (high - low <= block || asked >= MAX_PROBES) return false
        val middle = middle()
        val sentences = (middle - 1 downTo maxOf(low, middle - 2 * PROBES_PER_STEP))
            .mapNotNull { sentenceFor(path[it]) }
            .distinctBy { it.id }
            .take(PROBES_PER_STEP)
        if (sentences.isEmpty()) {
            low = middle // nothing to ask about here: skip ahead rather than stall
            return startStep()
        }
        allUnderstood = true
        pending.addAll(sentences)
        return true
    }

    companion object {
        const val PROBES_PER_STEP = 2

        /** About 10 seconds per sentence: 2 minutes. */
        const val MAX_PROBES = 12
    }
}

/**
 * Marks the first [wordsPlaced] path words as heard by recording each one's teaching sentence as understood,
 * a second apart, just before [at]. They are known-provisional: their memory is a single good review, so they
 * come back as reviews within days, and a word the learner didn't really know corrects itself.
 */
internal fun placementAnswers(path: List<Word>, wordsPlaced: Int, sentences: List<Sentence>, at: Instant): List<AnswerRecord> {
    val placed = path.take(wordsPlaced)
    val heard = mutableSetOf<WordId>()
    val records = mutableListOf<AnswerRecord>()
    for (word in placed) {
        if (word.id in heard) continue
        val sentence = sentences.firstOrNull { word.id in it.wordIds && (it.wordIds - heard - word.id).isEmpty() }
            ?: sentences.firstOrNull { word.id in it.wordIds }
            ?: continue
        records += AnswerRecord(sentence.id, Answer.Understood, Instant.EPOCH)
        heard += sentence.wordIds
    }
    return records.mapIndexed { i, r -> r.copy(at = at.minus(Duration.ofSeconds((records.size - i).toLong()))) }
}
