package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant

/** An i+1 sentence: every word in it is known except [newWord]. */
data class LessonItem(
    val sentence: Sentence,
    val newWord: Word,
)

data class Lesson(val items: List<LessonItem>)

/**
 * All learning logic, behind a small interface. Time is always passed in; the engine has no clock.
 */
class LearningEngine(
    private val content: ContentSource,
    private val store: LearnerStore,
    private val maxNewWordsPerLesson: Int = 8,
) {
    private val sentencesById by lazy { content.sentences().associateBy { it.id } }

    fun nextLesson(at: Instant): Lesson {
        val met = metWords().toMutableSet()
        val items = mutableListOf<LessonItem>()
        for (word in content.words().sortedBy { it.rank }) {
            if (items.size == maxNewWordsPerLesson) break
            if (word.id in met) continue
            val sentence = content.sentences().firstOrNull { it.teachesOnly(word.id, met) } ?: continue
            items += LessonItem(sentence, word)
            met += word.id
        }
        return Lesson(items)
    }

    fun recordAnswer(sentenceId: SentenceId, answer: Answer, at: Instant) {
        store.append(AnswerRecord(sentenceId, answer, at))
    }

    /** Words the learner has already heard in an answered sentence. */
    private fun metWords(): Set<WordId> =
        store.answers().flatMapTo(mutableSetOf()) { sentencesById[it.sentenceId]?.wordIds.orEmpty() }

    private fun Sentence.teachesOnly(newWord: WordId, met: Set<WordId>): Boolean =
        newWord in wordIds && (wordIds - met) == setOf(newWord)
}
