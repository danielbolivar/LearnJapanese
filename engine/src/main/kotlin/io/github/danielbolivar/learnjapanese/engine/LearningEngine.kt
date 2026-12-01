package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/** An i+1 sentence: every word in it is known except [newWord]. */
data class LessonItem(
    val sentence: Sentence,
    val newWord: Word,
)

data class Lesson(val items: List<LessonItem>)

/** How far the learner has come: words already heard in an answered sentence, out of the whole course. */
data class Progress(val wordsHeard: Int, val courseWords: Int)

/**
 * All learning logic, behind a small interface. Time is always passed in; the engine has no clock.
 */
class LearningEngine(
    private val content: ContentSource,
    private val store: LearnerStore,
    private val maxNewWordsPerLesson: Int = 8,
    /** The learner's time zone, for telling days apart. */
    private val zone: ZoneId = ZoneOffset.UTC,
) {
    private val sentencesById by lazy { content.sentences().associateBy { it.id } }
    private val dictionary = Dictionary(content)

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

    fun progress(): Progress = Progress(wordsHeard = metWords().size, courseWords = content.words().size)

    /** The dictionary entry of a tapped token and where the learner stands with it; null for punctuation. */
    fun lookUp(token: Token): WordLookup? {
        val entry = dictionary.entryFor(token) ?: return null
        return WordLookup(entry, token.wordId, token.wordId?.let(::wordStatus))
    }

    /**
     * Known word rule (GLOSSARY.md): understood in at least [KNOWN_MIN_SENTENCES] different sentences,
     * on at least [KNOWN_MIN_DAYS] different days. Spaced repetition (#7) may refine this rule.
     */
    fun wordStatus(id: WordId): WordStatus {
        val answers = store.answers().filter { id in sentencesById[it.sentenceId]?.wordIds.orEmpty() }
        if (answers.isEmpty()) return WordStatus.New
        val understood = answers.filter { it.answer == Answer.Understood }
        val sentences = understood.mapTo(mutableSetOf()) { it.sentenceId }
        val days = understood.mapTo(mutableSetOf()) { it.at.atZone(zone).toLocalDate() }
        return if (sentences.size >= KNOWN_MIN_SENTENCES && days.size >= KNOWN_MIN_DAYS) WordStatus.Known else WordStatus.Heard
    }

    /** Words the learner has already heard in an answered sentence. */
    private fun metWords(): Set<WordId> =
        store.answers().flatMapTo(mutableSetOf()) { sentencesById[it.sentenceId]?.wordIds.orEmpty() }

    private fun Sentence.teachesOnly(newWord: WordId, met: Set<WordId>): Boolean =
        newWord in wordIds && (wordIds - met) == setOf(newWord)

    private companion object {
        const val KNOWN_MIN_SENTENCES = 3
        const val KNOWN_MIN_DAYS = 2
    }
}
