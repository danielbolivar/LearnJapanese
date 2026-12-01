package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant

/**
 * The learner's progress as a plain text file, for export and import. The answer log is the source of
 * truth, so it is all the file holds: a header line, then one tab-separated line per answer.
 *
 * ```
 * learnjapanese-progress	1
 * answer	1796115600000	kore-wa	Understood
 * ```
 */
object ProgressFile {
    const val VERSION = 1
    private const val MAGIC = "learnjapanese-progress"

    fun encode(answers: List<AnswerRecord>): String = buildString {
        append(MAGIC).append('\t').append(VERSION).append('\n')
        for (a in answers) {
            append("answer\t").append(a.at.toEpochMilli()).append('\t').append(a.sentenceId.value).append('\t').append(a.answer.name).append('\n')
        }
    }

    /** Reads a file written by [encode]. Rejects anything else whole, so a bad file never half-replaces progress. */
    fun decode(text: String): List<AnswerRecord> {
        val lines = text.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotEmpty() }.toList()
        val header = lines.firstOrNull()?.split('\t') ?: throw InvalidProgressFile("empty file")
        if (header.size != 2 || header[0] != MAGIC) throw InvalidProgressFile("not a LearnJapanese progress file")
        val version = header[1].toIntOrNull() ?: throw InvalidProgressFile("unreadable version")
        if (version > VERSION) throw InvalidProgressFile("made by a newer version of the app", newerVersion = true)
        if (version < 1) throw InvalidProgressFile("unknown version $version")
        return lines.drop(1).mapIndexed { i, line ->
            val f = line.split('\t')
            val lineNumber = i + 2
            if (f.size != 4 || f[0] != "answer") throw InvalidProgressFile("line $lineNumber is not an answer")
            val at = f[1].toLongOrNull()?.let(Instant::ofEpochMilli) ?: throw InvalidProgressFile("line $lineNumber has a bad time")
            if (f[2].isBlank()) throw InvalidProgressFile("line $lineNumber has no sentence")
            val answer = Answer.entries.firstOrNull { it.name == f[3] } ?: throw InvalidProgressFile("line $lineNumber has a bad answer")
            AnswerRecord(SentenceId(f[2]), answer, at)
        }
    }
}

class InvalidProgressFile(message: String, val newerVersion: Boolean = false) : Exception(message)
