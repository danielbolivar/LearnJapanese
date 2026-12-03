package io.github.danielbolivar.learnjapanese.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.AnswerRecord
import io.github.danielbolivar.learnjapanese.engine.ExerciseKind
import io.github.danielbolivar.learnjapanese.engine.ExerciseResult
import io.github.danielbolivar.learnjapanese.engine.FinishedLesson
import io.github.danielbolivar.learnjapanese.engine.GrammarNoteRead
import io.github.danielbolivar.learnjapanese.engine.GrammarPoint
import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import io.github.danielbolivar.learnjapanese.engine.ListeningCheck
import io.github.danielbolivar.learnjapanese.engine.ProgressData
import io.github.danielbolivar.learnjapanese.engine.SentenceId
import io.github.danielbolivar.learnjapanese.engine.WordId
import java.time.Instant
import java.time.LocalDate

/** The learner's answer log, exercise results, finished lessons, listening check-ins and grammar notes read, stored only on this phone (learner.db). Blocking: call off the main thread. */
class DeviceLearnerStore(context: Context) : LearnerStore {
    private val helper = object : SQLiteOpenHelper(context, "learner.db", null, 5) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE answer (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "sentence_id TEXT NOT NULL, " +
                    "answer TEXT NOT NULL, " +
                    "at_epoch_ms INTEGER NOT NULL)",
            )
            createFinishedLessonTable(db)
            createExerciseTable(db)
            createCheckInTable(db)
            createGrammarNoteTable(db)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) createFinishedLessonTable(db)
            if (oldVersion < 3) createExerciseTable(db)
            if (oldVersion < 4) createCheckInTable(db)
            if (oldVersion < 5) createGrammarNoteTable(db)
        }

        /** One row per grammar note read: `point` is a GrammarPoint name. */
        private fun createGrammarNoteTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS grammar_note (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "point TEXT NOT NULL, " +
                    "at_epoch_ms INTEGER NOT NULL)",
            )
        }

        /** One row per listening check-in: `right` of `total` unseen sentences understood. */
        private fun createCheckInTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS check_in (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "at_epoch_ms INTEGER NOT NULL, " +
                    "right_count INTEGER NOT NULL, " +
                    "total INTEGER NOT NULL)",
            )
        }

        /** One row per exercise; `is_right` is 1 or 0 and grades only `word_id`. */
        private fun createExerciseTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS exercise (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "kind TEXT NOT NULL, " +
                    "sentence_id TEXT NOT NULL, " +
                    "word_id TEXT NOT NULL, " +
                    "is_right INTEGER NOT NULL, " +
                    "at_epoch_ms INTEGER NOT NULL)",
            )
        }

        /** `local_date` is the phone's calendar date when the lesson finished (ISO, e.g. 2026-12-01); it never moves. */
        private fun createFinishedLessonTable(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS finished_lesson (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "at_epoch_ms INTEGER NOT NULL, " +
                    "local_date TEXT NOT NULL)",
            )
        }
    }

    override fun answers(): List<AnswerRecord> =
        helper.readableDatabase.rawQuery("SELECT sentence_id, answer, at_epoch_ms FROM answer ORDER BY id", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(AnswerRecord(SentenceId(c.getString(0)), Answer.valueOf(c.getString(1)), Instant.ofEpochMilli(c.getLong(2))))
                }
            }
        }

    override fun append(record: AnswerRecord) {
        helper.writableDatabase.insertOrThrow("answer", null, record.toValues())
    }

    /** Replaces all progress in one transaction, for importing a progress file: all or nothing. */
    fun replaceAll(data: ProgressData) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("answer", null, null)
            db.delete("finished_lesson", null, null)
            db.delete("exercise", null, null)
            db.delete("check_in", null, null)
            db.delete("grammar_note", null, null)
            data.answers.forEach { db.insertOrThrow("answer", null, it.toValues()) }
            data.finishedLessons.forEach { db.insertOrThrow("finished_lesson", null, it.toValues()) }
            data.exerciseResults.forEach { db.insertOrThrow("exercise", null, it.toValues()) }
            data.listeningChecks.forEach { db.insertOrThrow("check_in", null, it.toValues()) }
            data.grammarNotes.forEach { db.insertOrThrow("grammar_note", null, it.toValues()) }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun AnswerRecord.toValues() = ContentValues().apply {
        put("sentence_id", sentenceId.value)
        put("answer", answer.name)
        put("at_epoch_ms", at.toEpochMilli())
    }

    override fun finishedLessons(): List<FinishedLesson> =
        helper.readableDatabase.rawQuery("SELECT at_epoch_ms, local_date FROM finished_lesson ORDER BY id", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(FinishedLesson(Instant.ofEpochMilli(c.getLong(0)), LocalDate.parse(c.getString(1))))
                }
            }
        }

    override fun appendFinishedLesson(record: FinishedLesson) {
        helper.writableDatabase.insertOrThrow("finished_lesson", null, record.toValues())
    }

    private fun FinishedLesson.toValues() = ContentValues().apply {
        put("at_epoch_ms", at.toEpochMilli())
        put("local_date", date.toString())
    }

    override fun exerciseResults(): List<ExerciseResult> =
        helper.readableDatabase.rawQuery("SELECT kind, sentence_id, word_id, is_right, at_epoch_ms FROM exercise ORDER BY id", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val kind = ExerciseKind.entries.firstOrNull { it.name == c.getString(0) } ?: continue
                    add(ExerciseResult(kind, SentenceId(c.getString(1)), WordId(c.getString(2)), c.getInt(3) == 1, Instant.ofEpochMilli(c.getLong(4))))
                }
            }
        }

    override fun appendExerciseResult(result: ExerciseResult) {
        helper.writableDatabase.insertOrThrow("exercise", null, result.toValues())
    }

    private fun ExerciseResult.toValues() = ContentValues().apply {
        put("kind", kind.name)
        put("sentence_id", sentenceId.value)
        put("word_id", wordId.value)
        put("is_right", if (right) 1 else 0)
        put("at_epoch_ms", at.toEpochMilli())
    }

    override fun listeningChecks(): List<ListeningCheck> =
        helper.readableDatabase.rawQuery("SELECT at_epoch_ms, right_count, total FROM check_in ORDER BY id", null).use { c ->
            buildList {
                while (c.moveToNext()) add(ListeningCheck(Instant.ofEpochMilli(c.getLong(0)), c.getInt(1), c.getInt(2)))
            }
        }

    override fun appendListeningCheck(check: ListeningCheck) {
        helper.writableDatabase.insertOrThrow("check_in", null, check.toValues())
    }

    private fun ListeningCheck.toValues() = ContentValues().apply {
        put("at_epoch_ms", at.toEpochMilli())
        put("right_count", right)
        put("total", total)
    }

    override fun grammarNotesRead(): List<GrammarNoteRead> =
        helper.readableDatabase.rawQuery("SELECT point, at_epoch_ms FROM grammar_note ORDER BY id", null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val point = GrammarPoint.entries.firstOrNull { it.name == c.getString(0) } ?: continue
                    add(GrammarNoteRead(point, Instant.ofEpochMilli(c.getLong(1))))
                }
            }
        }

    override fun appendGrammarNoteRead(note: GrammarNoteRead) {
        helper.writableDatabase.insertOrThrow("grammar_note", null, note.toValues())
    }

    private fun GrammarNoteRead.toValues() = ContentValues().apply {
        put("point", point.name)
        put("at_epoch_ms", at.toEpochMilli())
    }
}
