package io.github.danielbolivar.learnjapanese

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.danielbolivar.learnjapanese.audio.SentencePlayer
import io.github.danielbolivar.learnjapanese.ui.HomeScreen
import io.github.danielbolivar.learnjapanese.ui.LearnJapaneseTheme
import io.github.danielbolivar.learnjapanese.ui.LessonDoneScreen
import io.github.danielbolivar.learnjapanese.ui.LessonScreen
import io.github.danielbolivar.learnjapanese.ui.LessonViewModel
import io.github.danielbolivar.learnjapanese.ui.Screen
import io.github.danielbolivar.learnjapanese.update.AppUpdater

class MainActivity : ComponentActivity() {
    override fun onStop() {
        super.onStop()
        // Updates install when the learner leaves the app, never in the middle of a lesson.
        if (!isChangingConfigurations) {
            val updater = (application as LearnJapaneseApp).updater ?: return
            Thread { updater.installIfReady() }.start()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as LearnJapaneseApp
        setContent {
            LearnJapaneseTheme {
                val model: LessonViewModel = viewModel(factory = viewModelFactory { initializer { LessonViewModel(app.engine) } })
                App(model)
            }
        }
    }
}

@Composable
private fun App(model: LessonViewModel) {
    val context = LocalContext.current
    val player = remember { SentencePlayer(context) }
    DisposableEffect(player) { onDispose { player.release() } }
    val screen by model.screen.collectAsStateWithLifecycle()

    Scaffold { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (val s = screen) {
            is Screen.Home -> {
                val confirmation by AppUpdater.confirmation.collectAsStateWithLifecycle()
                HomeScreen(
                    s,
                    onContinue = model::startLesson,
                    updateReady = confirmation != null,
                    onUpdate = { confirmation?.let { context.startActivity(it.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } },
                    modifier = modifier,
                )
            }
            is Screen.Lesson -> {
                // Each sentence plays on its own, before any text is shown.
                LaunchedEffect(s.item.sentence.id) { player.play(s.item.sentence.audio) }
                BackHandler { player.stop(); model.goHome() }
                LessonScreen(
                    state = s,
                    onReplay = { player.play(s.item.sentence.audio) },
                    onSlow = { player.play(s.item.sentence.slowAudio) },
                    onReveal = model::reveal,
                    onAnswer = model::answer,
                    onClose = { player.stop(); model.goHome() },
                    modifier = modifier,
                )
            }
            is Screen.LessonDone -> LessonDoneScreen(s, onHome = model::goHome, modifier = modifier)
        }
    }
}
