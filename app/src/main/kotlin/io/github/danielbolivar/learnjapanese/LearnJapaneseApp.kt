package io.github.danielbolivar.learnjapanese

import android.app.Application
import io.github.danielbolivar.learnjapanese.data.ContentBundle
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class LearnJapaneseApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The engine, ready once the content bundle has been loaded off the main thread. */
    lateinit var engine: Deferred<LearningEngine>
        private set

    override fun onCreate() {
        super.onCreate()
        engine = scope.async { LearningEngine(ContentBundle.load(this@LearnJapaneseApp), DeviceLearnerStore(this@LearnJapaneseApp)) }
    }
}
