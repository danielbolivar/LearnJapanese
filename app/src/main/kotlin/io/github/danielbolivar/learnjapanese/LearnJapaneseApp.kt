package io.github.danielbolivar.learnjapanese

import android.app.Application
import android.os.SystemClock
import io.github.danielbolivar.learnjapanese.audio.AudioPacks
import io.github.danielbolivar.learnjapanese.data.ContentBundle
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import io.github.danielbolivar.learnjapanese.engine.ExerciseKind
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import io.github.danielbolivar.learnjapanese.reminder.DailyReminder
import io.github.danielbolivar.learnjapanese.reminder.EveningReview
import io.github.danielbolivar.learnjapanese.ui.ThemeSettings
import io.github.danielbolivar.learnjapanese.update.AppUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicBoolean

class LearnJapaneseApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, ready once the content bundle has been loaded off the main thread. */
    lateinit var engine: Deferred<LearningEngine>
        private set

    /** Self-updater from GitHub Releases; only in release builds, which are the ones signed for updates. */
    val updater: AppUpdater? by lazy {
        if (BuildConfig.DEBUG) null else AppUpdater(this, BuildConfig.VERSION_CODE)
    }

    private val checking = AtomicBoolean(false)
    @Volatile private var lastCheck = 0L

    /**
     * Looks for a newer release in the background: when the app starts and each time the learner comes
     * back to it, at most every 10 minutes. A downloaded update installs when the learner leaves the app.
     */
    fun checkForUpdates() {
        val updater = updater ?: return
        val now = SystemClock.elapsedRealtime()
        if (lastCheck != 0L && now - lastCheck < CHECK_EVERY_MS) return
        if (!checking.compareAndSet(false, true)) return
        lastCheck = now
        scope.launch {
            try {
                updater.checkAndDownload()
            } finally {
                checking.set(false)
            }
        }
    }

    /** Audio that downloads once instead of shipping in the APK (ADR 0006). */
    val audioPacks: AudioPacks by lazy { AudioPacks(this) }

    private val syncingAudio = AtomicBoolean(false)

    /** Downloads the audio packs not yet on the phone; at start and each time the learner comes back. */
    fun syncAudio() {
        if (!syncingAudio.compareAndSet(false, true)) return
        scope.launch {
            try {
                audioPacks.sync()
            } finally {
                syncingAudio.set(false)
            }
        }
    }

    /** The learner's history on this phone; the engine and export/import share it. */
    val learnerStore: DeviceLearnerStore by lazy { DeviceLearnerStore(this) }

    /** The learner's colors, read once at start so the first frame already uses them. */
    val themeSettings: ThemeSettings by lazy { ThemeSettings(this) }

    override fun onCreate() {
        super.onCreate()
        checkForUpdates()
        syncAudio()
        // Also covers settings restored from a backup on a new phone.
        DailyReminder.schedule(this)
        EveningReview.schedule(this)
        engine = scope.async {
            LearningEngine(
                ContentBundle.load(this@LearnJapaneseApp),
                learnerStore,
                zone = ZoneId.systemDefault(),
                exerciseKinds = ExerciseKind.entries.toSet(),
                // A word is known only once it was also produced (Build it or Say it), not only recognized.
                knownNeedsProduction = true,
                // Short lessons: a few new words, each retrieved again in the lesson, plus recent mistakes relived.
                maxNewWordsPerLesson = 4,
                maxReviewsPerLesson = 5,
                maxItemsPerLesson = 10,
                mistakesPerLesson = 2,
            )
        }
    }

    private companion object {
        const val CHECK_EVERY_MS = 10 * 60 * 1000L
    }
}
