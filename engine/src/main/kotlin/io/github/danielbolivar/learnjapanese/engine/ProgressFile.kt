package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** Everything the learner's progress is made of: the answer log and the finished lessons (for the streak). */
data class ProgressData(
    val answers: List<AnswerRecord>,
    val finishedLessons: List<FinishedLesson> = emptyList(),
    val exerciseResults: List<ExerciseResult> = emptyList(),
    val listeningChecks: List<ListeningCheck> = emptyList(),
    val grammarNotes: List<GrammarNoteRead> = emptyList(),
)

/**
 * The learner's progress as a plain text file, for export and import: a header line, then one
 * tab-separated line per answer and per finished lesson. Word memory is rebuilt from the answers, so
 * it is not in the file. Version 1 files (answers only), 2 (no exercises), 3 (no check-ins) and 4 (no grammar notes) still import.
 *
 * ```
 * learnjapanese-progress	5
 * answer	1796115600000	kore-wa	Understood
 * lesson	1796115900000	2026-12-01
 * exercise	1796115700000	kore-wa	これ	FillGap	right
 * check	1796116000000	8	10
 * note	1796116100000	Polite
 * ```
 */
object ProgressFile {
    const val VERSION = 5
    private const val MAGIC = "learnjapanese-progress"

    fun encode(data: ProgressData): String = buildString {
        append(MAGIC).append('\t').append(VERSION).append('\n')
        for (a in data.answers) {
            append("answer\t").append(a.at.toEpochMilli()).append('\t').append(a.sentenceId.value).append('\t').append(a.answer.name).append('\n')
        }
        for (l in data.finishedLessons) {
            append("lesson\t").append(l.at.toEpochMilli()).append('\t').append(l.date).append('\n')
        }
        for (e in data.exerciseResults) {
            append("exercise\t").append(e.at.toEpochMilli()).append('\t').append(e.sentenceId.value).append('\t')
                .append(e.wordId.value).append('\t').append(e.kind.name).append('\t').append(if (e.right) "right" else "wrong").append('\n')
        }
        for (c in data.listeningChecks) {
            append("check\t").append(c.at.toEpochMilli()).append('\t').append(c.right).append('\t').append(c.total).append('\n')
        }
        for (n in data.grammarNotes) {
            append("note\t").append(n.at.toEpochMilli()).append('\t').append(n.point.name).append('\n')
        }
    }

    /** Reads a file written by [encode]. Rejects anything else whole, so a bad file never half-replaces progress. */
    fun decode(text: String): ProgressData {
        val lines = text.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotEmpty() }.toList()
        val header = lines.firstOrNull()?.split('\t') ?: throw InvalidProgressFile("empty file")
        if (header.size != 2 || header[0] != MAGIC) throw InvalidProgressFile("not a LearnJapanese progress file")
        val version = header[1].toIntOrNull() ?: throw InvalidProgressFile("unreadable version")
        if (version > VERSION) throw InvalidProgressFile("made by a newer version of the app", newerVersion = true)
        if (version < 1) throw InvalidProgressFile("unknown version $version")
        val answers = mutableListOf<AnswerRecord>()
        val lessons = mutableListOf<FinishedLesson>()
        val exercises = mutableListOf<ExerciseResult>()
        val checks = mutableListOf<ListeningCheck>()
        val notes = mutableListOf<GrammarNoteRead>()
        lines.drop(1).forEachIndexed { i, line ->
            val f = line.split('\t')
            val lineNumber = i + 2
            val at = f.getOrNull(1)?.toLongOrNull()?.let(Instant::ofEpochMilli)
            when {
                f[0] == "answer" && f.size == 4 -> {
                    at ?: throw InvalidProgressFile("line $lineNumber has a bad time")
                    if (f[2].isBlank()) throw InvalidProgressFile("line $lineNumber has no sentence")
                    val answer = Answer.entries.firstOrNull { it.name == f[3] } ?: throw InvalidProgressFile("line $lineNumber has a bad answer")
                    answers += AnswerRecord(SentenceId(f[2]), answer, at)
                }
                f[0] == "lesson" && f.size == 3 && version >= 2 -> {
                    at ?: throw InvalidProgressFile("line $lineNumber has a bad time")
                    val date = try {
                        LocalDate.parse(f[2])
                    } catch (e: DateTimeParseException) {
                        throw InvalidProgressFile("line $lineNumber has a bad date")
                    }
                    lessons += FinishedLesson(at, date)
                }
                f[0] == "exercise" && f.size == 6 && version >= 3 -> {
                    at ?: throw InvalidProgressFile("line $lineNumber has a bad time")
                    if (f[2].isBlank() || f[3].isBlank()) throw InvalidProgressFile("line $lineNumber has no sentence or word")
                    val kind = ExerciseKind.entries.firstOrNull { it.name == f[4] } ?: throw InvalidProgressFile("line $lineNumber has a bad exercise")
                    val right = when (f[5]) {
                        "right" -> true
                        "wrong" -> false
                        else -> throw InvalidProgressFile("line $lineNumber has a bad result")
                    }
                    exercises += ExerciseResult(kind, SentenceId(f[2]), WordId(f[3]), right, at)
                }
                f[0] == "check" && f.size == 4 && version >= 4 -> {
                    at ?: throw InvalidProgressFile("line $lineNumber has a bad time")
                    val right = f[2].toIntOrNull()
                    val total = f[3].toIntOrNull()
                    if (right == null || total == null || right < 0 || total < right) {
                        throw InvalidProgressFile("line $lineNumber has a bad check-in")
                    }
                    checks += ListeningCheck(at, right, total)
                }
                f[0] == "note" && f.size == 3 && version >= 5 -> {
                    at ?: throw InvalidProgressFile("line $lineNumber has a bad time")
                    // A note this version doesn't know is skipped, not an error: it would simply show again.
                    GrammarPoint.entries.firstOrNull { it.name == f[2] }?.let { notes += GrammarNoteRead(it, at) }
                }
                else -> throw InvalidProgressFile("line $lineNumber is not an answer, a lesson, an exercise, a check-in or a note")
            }
        }
        return ProgressData(answers, lessons, exercises, checks, notes)
    }
}

class InvalidProgressFile(message: String, val newerVersion: Boolean = false) : Exception(message)
