package io.github.danielbolivar.learnjapanese.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import io.github.danielbolivar.learnjapanese.engine.ContentSource
import io.github.danielbolivar.learnjapanese.engine.DictionaryEntry
import io.github.danielbolivar.learnjapanese.engine.EntryId
import io.github.danielbolivar.learnjapanese.engine.Episode
import io.github.danielbolivar.learnjapanese.engine.EpisodeId
import io.github.danielbolivar.learnjapanese.engine.EpisodeLine
import io.github.danielbolivar.learnjapanese.engine.EpisodeQuestion
import io.github.danielbolivar.learnjapanese.engine.FormMeaning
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
    private val entries: List<DictionaryEntry>,
    private val episodes: List<Episode>,
    private val formMeanings: List<FormMeaning>,
) : ContentSource {
    override fun words(): List<Word> = words
    override fun sentences(): List<Sentence> = sentences
    override fun entries(): List<DictionaryEntry> = entries
    override fun episodes(): List<Episode> = episodes
    override fun formMeanings(): List<FormMeaning> = formMeanings

    companion object {
        private const val ASSET = "content/content.db"
        const val AUDIO_DIR = "content/audio"

        /** Blocking: call off the main thread. */
        fun load(context: Context): ContentBundle {
            val file = copyFromAssets(context)
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                val hasDictionary = db.hasTable("entry")
                return ContentBundle(
                    readWords(db),
                    readSentences(db, hasDictionary),
                    if (hasDictionary) readEntries(db) else emptyList(),
                    if (db.hasTable("episode")) readEpisodes(db) else emptyList(),
                    if (db.hasTable("conjugated_form")) readFormMeanings(db) else emptyList(),
                )
            }
        }

        /** Who made each part of the content and under which license, as the bundle lists it. Blocking. */
        fun credits(context: Context): List<Credit> =
            SQLiteDatabase.openDatabase(copyFromAssets(context).path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                if (!db.hasTable("credit")) return emptyList()
                db.rawQuery("SELECT subject, credit, license FROM credit", null).use { c ->
                    buildList { while (c.moveToNext()) add(Credit(c.getString(0), c.getString(1), c.getString(2))) }
                }
            }

        /** Episodes easiest first, each with its lines in order and every line's tokens. */
        private fun readEpisodes(db: SQLiteDatabase): List<Episode> {
            val tokens = mutableMapOf<Pair<String, Int>, MutableList<Token>>()
            db.rawQuery(
                "SELECT episode_id, line, surface, reading, word_id, entry_id FROM episode_token ORDER BY episode_id, line, position",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    tokens.getOrPut(c.getString(0) to c.getInt(1)) { mutableListOf() } += Token(
                        surface = c.getString(2),
                        reading = c.getString(3),
                        wordId = c.getStringOrNull(4)?.let(::WordId),
                        entryId = c.getStringOrNull(5)?.let(::EntryId),
                    )
                }
            }
            val lines = mutableMapOf<String, MutableList<EpisodeLine>>()
            db.rawQuery(
                "SELECT episode_id, position, speaker, japanese, translation_en, translation_es, audio FROM episode_line ORDER BY episode_id, position",
                null,
            ).use { c ->
                while (c.moveToNext()) {
                    lines.getOrPut(c.getString(0)) { mutableListOf() } += EpisodeLine(
                        speaker = c.getString(2),
                        japanese = c.getString(3),
                        tokens = tokens[c.getString(0) to c.getInt(1)].orEmpty(),
                        translations = mapOf("en" to c.getString(4), "es" to c.getString(5)),
                        audio = c.getString(6),
                    )
                }
            }
            // Listening questions (bundles from M9 on): option -1 is the question, 0 the right answer.
            val texts = mutableMapOf<Pair<String, Int>, MutableList<Map<String, String>>>()
            if (db.hasTable("episode_question")) {
                db.rawQuery(
                    "SELECT episode_id, question, text_en, text_es FROM episode_question ORDER BY episode_id, question, option",
                    null,
                ).use { c ->
                    while (c.moveToNext()) {
                        texts.getOrPut(c.getString(0) to c.getInt(1)) { mutableListOf() } +=
                            mapOf("en" to c.getString(2), "es" to c.getString(3))
                    }
                }
            }
            val questions = texts.entries.sortedBy { it.key.second }.groupBy({ it.key.first }) { (_, t) ->
                EpisodeQuestion(question = t.first(), options = t.drop(1))
            }
            // Mini dialogues came later: older bundles have no dialogue column.
            val dialogue = if (db.hasColumn("episode", "dialogue")) "dialogue" else "0"
            return db.rawQuery("SELECT id, title_en, title_es, $dialogue FROM episode ORDER BY position", null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        val id = c.getString(0)
                        add(
                            Episode(
                                EpisodeId(id),
                                mapOf("en" to c.getString(1), "es" to c.getString(2)),
                                lines[id].orEmpty(),
                                questions[id].orEmpty(),
                                dialogue = c.getInt(3) == 1,
                            ),
                        )
                    }
                }
            }
        }

        private fun android.database.Cursor.getStringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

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
            // Parts of speech, for plausible exercise options (bundles from M8 on).
            val hasPos = db.rawQuery("SELECT 1 FROM pragma_table_info('word') WHERE name = 'pos'", null).use { it.moveToFirst() }
            val pos = if (hasPos) "pos" else "''"
            return db.rawQuery("SELECT id, rank, lemma, reading, meaning_en, meaning_es, $share, $pos FROM word ORDER BY rank", null).use { c ->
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
                                partOfSpeech = c.getString(7),
                            ),
                        )
                    }
                }
            }
        }

        private fun SQLiteDatabase.hasColumn(table: String, column: String): Boolean =
            rawQuery("PRAGMA table_info($table)", null).use { c ->
                val name = c.getColumnIndexOrThrow("name")
                generateSequence { if (c.moveToNext()) c.getString(name) else null }.any { it == column }
            }

        private fun SQLiteDatabase.hasTable(name: String): Boolean =
            rawQuery("SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(name)).use { it.moveToFirst() }

        private fun SQLiteDatabase.hasColumn(table: String, column: String): Boolean =
            rawQuery("SELECT 1 FROM pragma_table_info(?) WHERE name = ?", arrayOf(table, column)).use { it.moveToFirst() }

        /** What each conjugated form means (bundles from #61 on). */
        private fun readFormMeanings(db: SQLiteDatabase): List<FormMeaning> =
            db.rawQuery("SELECT surface, word_id, meaning_en, meaning_es FROM conjugated_form", null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(FormMeaning(c.getString(0), WordId(c.getString(1)), mapOf("en" to c.getString(2), "es" to c.getString(3))))
                    }
                }
            }

        /** Dictionary entries (bundles from #10 on). Older bundles have none; course words then fall back to the word list. */
        private fun readEntries(db: SQLiteDatabase): List<DictionaryEntry> =
            db.rawQuery("SELECT id, headword, reading, gloss_en, gloss_es, audio FROM entry", null).use { c ->
                buildList {
                    while (c.moveToNext()) {
                        add(
                            DictionaryEntry(
                                id = EntryId(c.getString(0)),
                                headword = c.getString(1),
                                reading = c.getString(2),
                                glosses = mapOf("en" to c.getString(3), "es" to c.getString(4)),
                                audio = if (c.isNull(5)) null else c.getString(5),
                            ),
                        )
                    }
                }
            }

        private fun readSentences(db: SQLiteDatabase, hasDictionary: Boolean): List<Sentence> {
            val entryColumn = if (hasDictionary) "entry_id" else "NULL"
            val tokens = db.rawQuery(
                "SELECT sentence_id, surface, reading, word_id, $entryColumn FROM token ORDER BY sentence_id, position",
                null,
            ).use { c ->
                val bySentence = mutableMapOf<String, MutableList<Token>>()
                while (c.moveToNext()) {
                    bySentence.getOrPut(c.getString(0)) { mutableListOf() } += Token(
                        surface = c.getString(1),
                        reading = c.getString(2),
                        wordId = if (c.isNull(3)) null else WordId(c.getString(3)),
                        entryId = if (c.isNull(4)) null else EntryId(c.getString(4)),
                    )
                }
                bySentence
            }
            // Bundles made before sentences named their voice have no voice column.
            val voiceColumn = if (db.hasColumn("sentence", "voice")) "voice" else "''"
            return db.rawQuery(
                "SELECT id, japanese, translation_en, translation_es, audio, audio_slow, $voiceColumn FROM sentence ORDER BY position",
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
                                voice = c.getString(6),
                            ),
                        )
                    }
                }
            }
        }
    }
}

/** One line of the content's credits: what it covers, who made it, and its license. */
data class Credit(val subject: String, val credit: String, val license: String)
