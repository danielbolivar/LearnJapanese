package io.github.danielbolivar.learnjapanese.handsfree

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import io.github.danielbolivar.learnjapanese.engine.Episode
import io.github.danielbolivar.learnjapanese.engine.EpisodeId
import io.github.danielbolivar.learnjapanese.engine.EpisodeLine
import io.github.danielbolivar.learnjapanese.engine.Sentence
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Hands-free review, for walks and commutes: audio only, played by the podcast player so it goes on with the
 * screen off. Each sentence is heard in Japanese, then a pause to understand it (or say what it means out loud),
 * then its meaning said by the phone's own text-to-speech, then the Japanese once more.
 * Retrieval with feedback (Karpicke & Roediger 2008; Pashler et al. 2005); saying it aloud helps (MacLeod et al. 2010).
 */
object HandsFree {
    val ID = EpisodeId("hands-free")

    /** What each line of a session is, in its speaker field: the Japanese, the pause, the meaning, the Japanese again. */
    const val FIRST = "J"
    const val PAUSE = "P"
    const val MEANING = "M"
    const val AGAIN = "J2"

    /** The pause to think after the Japanese. A design choice. */
    private const val PAUSE_MS = 3500

    /**
     * The session as an episode for the podcast player. Media ids that start with `file:` are files made here
     * (the pause and the spoken meanings); the rest are sentence audio from the bundle. A meaning the phone can't
     * speak in [language] is left out, and that sentence is heard twice with the pause in between.
     */
    suspend fun prepare(context: Context, sentences: List<Sentence>, language: String, title: String): Episode =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "hands-free").apply { mkdirs() }
            val pause = File(dir, "pause-$PAUSE_MS.wav").also { if (!it.exists()) writeSilence(it, PAUSE_MS) }
            val meanings = speak(context, dir, sentences, language)
            val lines = sentences.flatMap { s ->
                val meaning = s.translations[language].orEmpty()
                listOfNotNull(
                    EpisodeLine(FIRST, s.japanese, s.tokens, s.translations, s.audio),
                    EpisodeLine(PAUSE, "", emptyList(), emptyMap(), "file:${pause.path}"),
                    meanings[s.id.value]?.let { EpisodeLine(MEANING, meaning, emptyList(), s.translations, "file:${it.path}") },
                    EpisodeLine(AGAIN, s.japanese, s.tokens, s.translations, s.audio),
                )
            }
            Episode(ID, mapOf(language to title), lines)
        }

    /** Each sentence's meaning said by the phone's text-to-speech into a file (kept for next time). */
    private suspend fun speak(context: Context, dir: File, sentences: List<Sentence>, language: String): Map<String, File> {
        val wanted = sentences.associate { s ->
            val text = s.translations[language].orEmpty()
            s.id.value to (text to File(dir, "meaning-$language-${text.hashCode().toUInt()}.wav"))
        }.filterValues { (text, _) -> text.isNotBlank() }
        val missing = wanted.filterValues { (_, file) -> !file.exists() }
        if (missing.isNotEmpty()) {
            val tts = start(context) ?: return wanted.filterValues { (_, f) -> f.exists() }.mapValues { it.value.second }
            try {
                if (tts.setLanguage(Locale.forLanguageTag(language)) < TextToSpeech.LANG_AVAILABLE) {
                    return wanted.filterValues { (_, f) -> f.exists() }.mapValues { it.value.second }
                }
                for ((id, pair) in missing) {
                    val (text, file) = pair
                    val tmp = File(file.path + ".tmp")
                    if (synthesize(tts, text, tmp, id)) tmp.renameTo(file) else tmp.delete()
                }
            } finally {
                tts.shutdown()
            }
        }
        return wanted.filterValues { (_, f) -> f.exists() }.mapValues { it.value.second }
    }

    private suspend fun start(context: Context): TextToSpeech? = suspendCancellableCoroutine { cont ->
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (!cont.isActive) return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                cont.resume(engine)
            } else {
                engine?.shutdown()
                cont.resume(null)
            }
        }
    }

    private suspend fun synthesize(tts: TextToSpeech, text: String, file: File, id: String): Boolean =
        suspendCancellableCoroutine { cont ->
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == id && cont.isActive) cont.resume(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    if (utteranceId == id && cont.isActive) cont.resume(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    if (utteranceId == id && cont.isActive) cont.resume(false)
                }
            })
            if (tts.synthesizeToFile(text, Bundle(), file, id) != TextToSpeech.SUCCESS && cont.isActive) cont.resume(false)
        }

    /** A silent 16-bit mono WAV of [ms] milliseconds. */
    private fun writeSilence(file: File, ms: Int) {
        val rate = 16_000
        val samples = rate * ms / 1000
        val dataBytes = samples * 2
        RandomAccessFile(file, "rw").use { f ->
            f.setLength(0)
            fun int(v: Int) = f.write(byteArrayOf(v.toByte(), (v shr 8).toByte(), (v shr 16).toByte(), (v shr 24).toByte()))
            fun short(v: Int) = f.write(byteArrayOf(v.toByte(), (v shr 8).toByte()))
            f.write("RIFF".toByteArray()); int(36 + dataBytes); f.write("WAVE".toByteArray())
            f.write("fmt ".toByteArray()); int(16); short(1); short(1); int(rate); int(rate * 2); short(2); short(16)
            f.write("data".toByteArray()); int(dataBytes)
            f.write(ByteArray(dataBytes))
        }
    }
}
