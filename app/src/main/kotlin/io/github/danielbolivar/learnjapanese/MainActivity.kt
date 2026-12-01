package io.github.danielbolivar.learnjapanese

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.danielbolivar.learnjapanese.audio.SentencePlayer
import io.github.danielbolivar.learnjapanese.ui.ColorsScreen
import io.github.danielbolivar.learnjapanese.ui.HomeScreen
import io.github.danielbolivar.learnjapanese.ui.ThemeChoice
import io.github.danielbolivar.learnjapanese.ui.isDark
import io.github.danielbolivar.learnjapanese.ui.LearnJapaneseTheme
import io.github.danielbolivar.learnjapanese.ui.LessonDoneScreen
import io.github.danielbolivar.learnjapanese.ui.LessonScreen
import io.github.danielbolivar.learnjapanese.ui.LessonViewModel
import io.github.danielbolivar.learnjapanese.ui.Screen
import io.github.danielbolivar.learnjapanese.ui.SpeechTestScreen
import io.github.danielbolivar.learnjapanese.update.AppUpdater

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        // Coming back to the app is a good moment to look for a newer version.
        (application as LearnJapaneseApp).checkForUpdates()
    }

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
            val choice by app.themeSettings.choice.collectAsStateWithLifecycle()
            val dark = choice.isDark()
            // Status and navigation bar icons follow the app's own light or dark choice, not only the phone's.
            LaunchedEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            LearnJapaneseTheme(choice) {
                val model: LessonViewModel = viewModel(factory = viewModelFactory { initializer { LessonViewModel(app.engine) } })
                App(model, choice, onThemeChange = app.themeSettings::set)
            }
        }
    }
}

@Composable
private fun App(model: LessonViewModel, choice: ThemeChoice, onThemeChange: (ThemeChoice) -> Unit) {
    val context = LocalContext.current
    val player = remember { SentencePlayer(context) }
    DisposableEffect(player) { onDispose { player.release() } }
    val screen by model.screen.collectAsStateWithLifecycle()
    var showColors by rememberSaveable { mutableStateOf(false) }
    var showSpeechTest by rememberSaveable { mutableStateOf(false) }

    Scaffold { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        if (showSpeechTest) {
            BackHandler { showSpeechTest = false }
            SpeechTestScreen(onBack = { showSpeechTest = false }, modifier = modifier)
            return@Scaffold
        }
        if (showColors) {
            BackHandler { showColors = false }
            ColorsScreen(
                choice,
                onChange = onThemeChange,
                onBack = { showColors = false },
                modifier = modifier,
                onOpenSpeechTest = { showSpeechTest = true },
            )
            return@Scaffold
        }
        when (val s = screen) {
            is Screen.Home -> {
                val confirmation by AppUpdater.confirmation.collectAsStateWithLifecycle()
                HomeScreen(
                    s,
                    onContinue = model::startLesson,
                    onOpenColors = { showColors = true },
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
