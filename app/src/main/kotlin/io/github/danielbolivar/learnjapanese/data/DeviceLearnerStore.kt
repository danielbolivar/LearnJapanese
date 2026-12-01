package io.github.danielbolivar.learnjapanese.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.AnswerRecord
import io.github.danielbolivar.learnjapanese.engine.FinishedLesson
import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import io.github.danielbolivar.learnjapanese.engine.ProgressData
import io.github.danielbolivar.learnjapanese.engine.SentenceId
import java.time.Instant
import java.time.LocalDate

/** The learner's answer log and finished lessons, stored only on this phone (learner.db). Blocking: call off the main thread. */
class DeviceLearnerStore(context: Context) : LearnerStore {
    private val helper = object : SQLiteOpenHelper(context, "learner.db", null, 2) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE answer (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "sentence_id TEXT NOT NULL, " +
                    "answer TEXT NOT NULL, " +
                    "at_epoch_ms INTEGER NOT NULL)",
            )
            createFinishedLessonTable(db)
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) createFinishedLessonTable(db)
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
            data.answers.forEach { db.insertOrThrow("answer", null, it.toValues()) }
            data.finishedLessons.forEach { db.insertOrThrow("finished_lesson", null, it.toValues()) }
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
}
