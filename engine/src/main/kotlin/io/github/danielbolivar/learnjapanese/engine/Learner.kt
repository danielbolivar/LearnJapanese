package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant

enum class Answer { Understood, NotUnderstood }

data class AnswerRecord(
    val sentenceId: SentenceId,
    val answer: Answer,
    val at: Instant,
)

/** A listening check-in: [right] of [total] unseen sentences understood at near-native speed. */
data class ListeningCheck(val at: Instant, val right: Int, val total: Int) {
    val share: Double get() = if (total == 0) 0.0 else right.toDouble() / total
}

/** Port to the learner's history stored on the device. The answer log is the source of truth. */
interface LearnerStore {
    fun answers(): List<AnswerRecord>
    fun append(record: AnswerRecord)

    /** Every finished lesson, in the order they were recorded. */
    fun finishedLessons(): List<FinishedLesson>
    fun appendFinishedLesson(record: FinishedLesson)

    /** Every exercise result, in the order they were recorded. */
    fun exerciseResults(): List<ExerciseResult>
    fun appendExerciseResult(result: ExerciseResult)

    /** Every listening check-in, oldest first. */
    fun listeningChecks(): List<ListeningCheck> = emptyList()
    fun appendListeningCheck(check: ListeningCheck) {}

    /** Every grammar note the learner has read, oldest first. */
    fun grammarNotesRead(): List<GrammarNoteRead> = emptyList()
    fun appendGrammarNoteRead(note: GrammarNoteRead) {}
}
