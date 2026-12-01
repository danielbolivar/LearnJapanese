package io.github.danielbolivar.learnjapanese.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Whether this phone can recognize Japanese on the device right now. */
enum class SpeechAvailability {
    Ready,

    /** The phone's recognizer supports Japanese offline but hasn't downloaded it yet. */
    NeedsDownload,

    /** No on-device Japanese recognition: Repeat is skipped. */
    Unavailable,
}

/** What the recognizer reports while the learner speaks. */
sealed interface Heard {
    data object Ready : Heard
    data class Partial(val text: String) : Heard

    /** The recognizer's alternatives, best first. Empty when it heard nothing it could write down. */
    data class Final(val alternatives: List<String>) : Heard
    data class Failed(val error: Int) : Heard
}

/**
 * Japanese speech recognition with Android's on-device recognizer only, so audio never leaves the
 * phone (ADR 0004). Must be used from the main thread.
 */
class JapaneseSpeech(private val context: Context) {
    private var recognizer: SpeechRecognizer? = null

    suspend fun availability(): SpeechAvailability {
        if (!SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) return SpeechAvailability.Unavailable
        // Before Android 13 the recognizer can't be asked; trying it is the only check.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return SpeechAvailability.Ready
        val r = create() ?: return SpeechAvailability.Unavailable
        return suspendCancellableCoroutine { continuation ->
            r.checkRecognitionSupport(
                intent(),
                context.mainExecutor,
                object : RecognitionSupportCallback {
                    override fun onSupportResult(support: RecognitionSupport) {
                        r.destroy()
                        val result = when {
                            support.installedOnDeviceLanguages.any(::isJapanese) -> SpeechAvailability.Ready
                            support.pendingOnDeviceLanguages.any(::isJapanese) -> SpeechAvailability.NeedsDownload
                            support.supportedOnDeviceLanguages.any(::isJapanese) -> SpeechAvailability.NeedsDownload
                            else -> SpeechAvailability.Unavailable
                        }
                        if (continuation.isActive) continuation.resume(result)
                    }

                    override fun onError(error: Int) {
                        r.destroy()
                        if (continuation.isActive) continuation.resume(SpeechAvailability.Unavailable)
                    }
                },
            )
        }
    }

    /** Asks the phone to download Japanese for on-device recognition (Android 13+). */
    fun downloadJapanese() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val r = create() ?: return
        runCatching { r.triggerModelDownload(intent()) }
        r.destroy()
    }

    /** Listens once; the recognizer stops by itself when the learner stops talking. */
    fun listen(onHeard: (Heard) -> Unit) {
        release()
        val r = create() ?: return onHeard(Heard.Failed(SpeechRecognizer.ERROR_CLIENT))
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = onHeard(Heard.Ready)
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) onHeard(Heard.Partial(text))
            }

            override fun onResults(results: Bundle?) {
                release()
                onHeard(Heard.Final(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()))
            }

            override fun onError(error: Int) {
                release()
                // Silence or nothing recognizable is an attempt that heard nothing, not a failure.
                if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                    onHeard(Heard.Final(emptyList()))
                } else {
                    onHeard(Heard.Failed(error))
                }
            }
        })
        runCatching { r.startListening(intent()) }.onFailure {
            release()
            onHeard(Heard.Failed(SpeechRecognizer.ERROR_CLIENT))
        }
    }

    fun stop() {
        recognizer?.stopListening()
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun create(): SpeechRecognizer? =
        runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }.getOrNull()

    private fun intent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    }

    private fun isJapanese(tag: String) = tag.startsWith("ja")
}
