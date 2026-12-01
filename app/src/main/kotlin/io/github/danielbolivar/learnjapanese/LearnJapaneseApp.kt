package io.github.danielbolivar.learnjapanese

import android.app.Application
import io.github.danielbolivar.learnjapanese.data.ContentBundle
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import io.github.danielbolivar.learnjapanese.ui.ThemeSettings
import io.github.danielbolivar.learnjapanese.update.AppUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class LearnJapaneseApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, ready once the content bundle has been loaded off the main thread. */
    lateinit var engine: Deferred<LearningEngine>
        private set

    /** Self-updater from GitHub Releases; only in release builds, which are the ones signed for updates. */
    val updater: AppUpdater? by lazy {
        if (BuildConfig.DEBUG) null else AppUpdater(this, BuildConfig.VERSION_CODE)
    }

    /** The learner's colors, read once at start so the first frame already uses them. */
    val themeSettings: ThemeSettings by lazy { ThemeSettings(this) }

    override fun onCreate() {
        super.onCreate()
        updater?.let { scope.launch { it.checkAndDownload() } }
        engine = scope.async { LearningEngine(ContentBundle.load(this@LearnJapaneseApp), DeviceLearnerStore(this@LearnJapaneseApp)) }
    }
}
