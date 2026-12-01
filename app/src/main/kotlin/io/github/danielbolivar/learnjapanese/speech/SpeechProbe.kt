package io.github.danielbolivar.learnjapanese.speech

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognitionService
import android.speech.RecognitionSupport
import android.speech.RecognitionSupportCallback
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf

/**
 * Developer diagnostic for M5: can this phone recognize Japanese on the device, without internet?
 * Everything it learns is written to [log] so the owner can copy the report and send it back.
 * The recognizer only runs while the owner holds a test; no audio is stored or sent anywhere by the app.
 */
class SpeechProbe(private val context: Context) {
    val log = mutableStateListOf<String>()
    val listening = mutableStateOf(false)
    val partial = mutableStateOf("")

    private var recognizer: SpeechRecognizer? = null
    private var startedAt = 0L

    fun describeDevice() {
        log += "Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE}), Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}, build ${Build.DISPLAY}"
        log += "isRecognitionAvailable: ${SpeechRecognizer.isRecognitionAvailable(context)}"
        log += "isOnDeviceRecognitionAvailable: ${SpeechRecognizer.isOnDeviceRecognitionAvailable(context)}"
        val defaultService = runCatching { Settings.Secure.getString(context.contentResolver, "voice_recognition_service") }.getOrNull()
        log += "Default recognition service: ${defaultService ?: "(unreadable)"}"
        val services = context.packageManager.queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), 0)
        log += "Recognition services installed: " + services.joinToString { "${it.serviceInfo.packageName}/${it.serviceInfo.name}" }.ifEmpty { "none" }
    }

    /** Asks each recognizer which languages it has on the device (Android 13+). Must run on the main thread. */
    fun checkSupport() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            log += "checkRecognitionSupport needs Android 13; skipped"
            return
        }
        checkSupportOf("on-device", ::createOnDevice)
        checkSupportOf("default", { SpeechRecognizer.createSpeechRecognizer(context) })
        googleComponent()?.let { component ->
            checkSupportOf("google", { SpeechRecognizer.createSpeechRecognizer(context, component) })
        }
    }

    /** Asks the on-device recognizer to download Japanese, if it supports it but doesn't have it yet. */
    fun downloadJapanese() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            log += "triggerModelDownload needs Android 13; skipped"
            return
        }
        val r = createOnDevice() ?: return
        runCatching { r.triggerModelDownload(intent(preferOffline = true)) }
            .onSuccess { log += "Japanese download requested. Check again in a minute." }
            .onFailure { log += "triggerModelDownload failed: $it" }
        r.destroy()
    }

    /** Listens once with the given recognizer. [kind] is "on-device", "default" or "google". */
    fun listen(kind: String) {
        stop()
        val r = when (kind) {
            "on-device" -> createOnDevice()
            "google" -> googleComponent()?.let { SpeechRecognizer.createSpeechRecognizer(context, it) }
                ?: run { log += "[google] Google recognition service not found"; null }
            else -> SpeechRecognizer.createSpeechRecognizer(context)
        } ?: return
        recognizer = r
        partial.value = ""
        listening.value = true
        startedAt = SystemClock.elapsedRealtime()
        log += "[$kind] listening…"
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { log += "[$kind] ready after ${elapsed()} ms" }
            override fun onBeginningOfSpeech() { log += "[$kind] speech started" }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { log += "[$kind] speech ended at ${elapsed()} ms" }
            override fun onPartialResults(partialResults: Bundle?) {
                partial.value = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
            override fun onError(error: Int) {
                log += "[$kind] ERROR ${errorName(error)} ($error) after ${elapsed()} ms"
                finish()
            }
            override fun onResults(results: Bundle?) {
                val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
                val scores = results?.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                log += "[$kind] RESULT after ${elapsed()} ms:"
                texts.forEachIndexed { i, t -> log += "   ${i + 1}. $t" + (scores?.getOrNull(i)?.let { "  (confidence $it)" } ?: "") }
                if (texts.isEmpty()) log += "   (no text)"
                finish()
            }
        })
        runCatching { r.startListening(intent(preferOffline = true)) }
            .onFailure { log += "[$kind] startListening failed: $it"; finish() }
    }

    fun stop() {
        recognizer?.stopListening()
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
    }

    private fun finish() {
        listening.value = false
        partial.value = ""
        release()
    }

    private fun elapsed() = SystemClock.elapsedRealtime() - startedAt

    private fun createOnDevice(): SpeechRecognizer? =
        runCatching { SpeechRecognizer.createOnDeviceSpeechRecognizer(context) }
            .onFailure { log += "[on-device] cannot create: $it" }
            .getOrNull()

    private fun googleComponent(): ComponentName? =
        context.packageManager.queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), 0)
            .map { it.serviceInfo }
            .firstOrNull { it.packageName == "com.google.android.googlequicksearchbox" || it.packageName == "com.google.android.tts" }
            ?.let { ComponentName(it.packageName, it.name) }

    private fun checkSupportOf(label: String, create: () -> SpeechRecognizer?) {
        val r = runCatching { create() }.onFailure { log += "[$label] cannot create: $it" }.getOrNull() ?: return
        r.checkRecognitionSupport(
            intent(preferOffline = false),
            context.mainExecutor,
            object : RecognitionSupportCallback {
                override fun onSupportResult(support: RecognitionSupport) {
                    log += "[$label] installed on device: ${support.installedOnDeviceLanguages.japaneseFirst()}"
                    log += "[$label] downloading: ${support.pendingOnDeviceLanguages.japaneseFirst()}"
                    log += "[$label] can download: ${support.supportedOnDeviceLanguages.japaneseFirst()}"
                    log += "[$label] online only: ${support.onlineLanguages.japaneseFirst()}"
                    r.destroy()
                }

                override fun onError(error: Int) {
                    log += "[$label] checkRecognitionSupport ERROR ${errorName(error)} ($error)"
                    r.destroy()
                }
            },
        )
    }

    private fun intent(preferOffline: Boolean) = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ja-JP")
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        if (preferOffline) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
    }

    private fun List<String>.japaneseFirst(): String {
        if (isEmpty()) return "none"
        val ja = filter { it.startsWith("ja") }
        return (if (ja.isEmpty()) "NO JAPANESE" else "JAPANESE ${ja.joinToString()}") + " · ${size} languages"
    }

    private fun errorName(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "NETWORK_TIMEOUT"
        SpeechRecognizer.ERROR_NETWORK -> "NETWORK"
        SpeechRecognizer.ERROR_AUDIO -> "AUDIO"
        SpeechRecognizer.ERROR_SERVER -> "SERVER"
        SpeechRecognizer.ERROR_CLIENT -> "CLIENT"
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "SPEECH_TIMEOUT"
        SpeechRecognizer.ERROR_NO_MATCH -> "NO_MATCH"
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "RECOGNIZER_BUSY"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "INSUFFICIENT_PERMISSIONS"
        SpeechRecognizer.ERROR_TOO_MANY_REQUESTS -> "TOO_MANY_REQUESTS"
        SpeechRecognizer.ERROR_SERVER_DISCONNECTED -> "SERVER_DISCONNECTED"
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> "LANGUAGE_NOT_SUPPORTED"
        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> "LANGUAGE_UNAVAILABLE"
        SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT -> "CANNOT_CHECK_SUPPORT"
        SpeechRecognizer.ERROR_CANNOT_LISTEN_TO_DOWNLOAD_EVENTS -> "CANNOT_LISTEN_TO_DOWNLOAD_EVENTS"
        else -> "UNKNOWN"
    }
}
