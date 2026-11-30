package io.github.danielbolivar.learnjapanese.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.AnswerRecord
import io.github.danielbolivar.learnjapanese.engine.LearnerStore
import io.github.danielbolivar.learnjapanese.engine.SentenceId
import java.time.Instant

/** The learner's answer log, stored only on this phone (learner.db). Blocking: call off the main thread. */
class DeviceLearnerStore(context: Context) : LearnerStore {
    private val helper = object : SQLiteOpenHelper(context, "learner.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE answer (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "sentence_id TEXT NOT NULL, " +
                    "answer TEXT NOT NULL, " +
                    "at_epoch_ms INTEGER NOT NULL)",
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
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
        helper.writableDatabase.insertOrThrow(
            "answer",
            null,
            ContentValues().apply {
                put("sentence_id", record.sentenceId.value)
                put("answer", record.answer.name)
                put("at_epoch_ms", record.at.toEpochMilli())
            },
        )
    }
}
