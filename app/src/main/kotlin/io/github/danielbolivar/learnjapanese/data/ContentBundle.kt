package io.github.danielbolivar.learnjapanese.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import io.github.danielbolivar.learnjapanese.engine.ContentSource
import io.github.danielbolivar.learnjapanese.engine.Sentence
import io.github.danielbolivar.learnjapanese.engine.SentenceId
import io.github.danielbolivar.learnjapanese.engine.Token
import io.github.danielbolivar.learnjapanese.engine.Word
import io.github.danielbolivar.learnjapanese.engine.WordId
import java.io.File

/**
 * The read-only content bundle shipped inside the APK (assets/content/content.db), loaded once
 * into memory. Audio files live next to it in assets/content/audio/.
 */
class ContentBundle private constructor(
    private val words: List<Word>,
    private val sentences: List<Sentence>,
) : ContentSource {
    override fun words(): List<Word> = words
    override fun sentences(): List<Sentence> = sentences

    companion object {
        private const val ASSET = "content/content.db"
        const val AUDIO_DIR = "content/audio"

        /** Blocking: call off the main thread. */
        fun load(context: Context): ContentBundle {
            val file = copyFromAssets(context)
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                return ContentBundle(readWords(db), readSentences(db))
            }
        }

        /** SQLite can't open a file inside the APK, so the bundle is copied out once per app update. */
        private fun copyFromAssets(context: Context): File {
            val target = File(context.noBackupFilesDir, "content.db")
            val installedAt = context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
            if (!target.exists() || target.lastModified() < installedAt) {
                val tmp = File(target.path + ".tmp")
                context.assets.open(ASSET).use { input -> tmp.outputStream().use { input.copyTo(it) } }
                tmp.renameTo(target)
            }
            return target
        }

        private fun readWords(db: SQLiteDatabase): List<Word> {
            // Bundles from the content pipeline carry each word's share of spoken Japanese; the fixture doesn't.
            val hasShare = db.rawQuery("SELECT 1 FROM pragma_table_info('word') WHERE name = 'freq_share'", null).use { it.moveToFirst() }
            val share = if (hasShare) "freq_share" else "0.0"
            return db.rawQuery("SELECT id, rank, lemma, reading, meaning_en, meaning_es, $share FROM word ORDER BY rank", null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            Word(
                                id = WordId(c.getString(0)),
                                rank = c.getInt(1),
                                lemma = c.getString(2),
                                reading = c.getString(3),
                                meanings = mapOf("en" to c.getString(4), "es" to c.getString(5)),
                                frequencyShare = c.getDouble(6),
                            ),
                        )
                    }
                }
            }
        }

        private fun readSentences(db: SQLiteDatabase): List<Sentence> {
            val tokens = db.rawQuery(
                "SELECT sentence_id, surface, reading, word_id FROM token ORDER BY sentence_id, position",
                null,
            ).use { c ->
                val bySentence = mutableMapOf<String, MutableList<Token>>()
                while (c.moveToNext()) {
                    bySentence.getOrPut(c.getString(0)) { mutableListOf() } += Token(
                        surface = c.getString(1),
                        reading = c.getString(2),
                        wordId = if (c.isNull(3)) null else WordId(c.getString(3)),
                    )
                }
                bySentence
            }
            return db.rawQuery(
                "SELECT id, japanese, translation_en, translation_es, audio, audio_slow FROM sentence ORDER BY position",
                null,
            ).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val id = c.getString(0)
                        add(
                            Sentence(
                                id = SentenceId(id),
                                japanese = c.getString(1),
                                tokens = tokens[id].orEmpty(),
                                translations = mapOf("en" to c.getString(2), "es" to c.getString(3)),
                                audio = c.getString(4),
                                slowAudio = c.getString(5),
                            ),
                        )
                    }
                }
            }
        }
    }
}
