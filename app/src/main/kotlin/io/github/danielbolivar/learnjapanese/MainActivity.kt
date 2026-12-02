package io.github.danielbolivar.learnjapanese

import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.danielbolivar.learnjapanese.audio.AudioPacks
import io.github.danielbolivar.learnjapanese.audio.SentencePlayer
import io.github.danielbolivar.learnjapanese.data.DeviceLearnerStore
import io.github.danielbolivar.learnjapanese.reminder.DailyReminder
import io.github.danielbolivar.learnjapanese.reminder.ReminderSettings
import io.github.danielbolivar.learnjapanese.ui.AppLanguage
import io.github.danielbolivar.learnjapanese.ui.ColorsScreen
import io.github.danielbolivar.learnjapanese.ui.DictionarySheet
import io.github.danielbolivar.learnjapanese.ui.HomeScreen
import io.github.danielbolivar.learnjapanese.ui.ThemeChoice
import io.github.danielbolivar.learnjapanese.ui.isDark
import io.github.danielbolivar.learnjapanese.ui.LearnJapaneseTheme
import io.github.danielbolivar.learnjapanese.ui.LessonDoneScreen
import io.github.danielbolivar.learnjapanese.ui.LessonScreen
import io.github.danielbolivar.learnjapanese.ui.LessonViewModel
import io.github.danielbolivar.learnjapanese.ui.untilNextLocalDay
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.danielbolivar.learnjapanese.ui.PlacementOffer
import io.github.danielbolivar.learnjapanese.ui.PlacementScreen
import io.github.danielbolivar.learnjapanese.ui.WelcomeScreen
import io.github.danielbolivar.learnjapanese.ui.ProgressSection
import io.github.danielbolivar.learnjapanese.ui.RepeatScreen
import io.github.danielbolivar.learnjapanese.ui.ProgressScreen
import io.github.danielbolivar.learnjapanese.ui.Screen
import io.github.danielbolivar.learnjapanese.ui.SettingsScreen
import io.github.danielbolivar.learnjapanese.ui.SourcesScreen
import io.github.danielbolivar.learnjapanese.ui.PodcastScreen
import io.github.danielbolivar.learnjapanese.ui.EpisodeQuizScreen
import io.github.danielbolivar.learnjapanese.ui.EpisodeScreen
import io.github.danielbolivar.learnjapanese.ui.DialogueScreen
import io.github.danielbolivar.learnjapanese.ui.ReadingScreen
import io.github.danielbolivar.learnjapanese.engine.ReadingItem
import io.github.danielbolivar.learnjapanese.ui.HandsFreeScreen
import io.github.danielbolivar.learnjapanese.handsfree.HandsFree
import io.github.danielbolivar.learnjapanese.engine.Episode
import io.github.danielbolivar.learnjapanese.ui.appLanguage
import io.github.danielbolivar.learnjapanese.podcast.PodcastPlayer
import io.github.danielbolivar.learnjapanese.engine.EpisodeStatus
import io.github.danielbolivar.learnjapanese.ui.SpeechTestScreen
import io.github.danielbolivar.learnjapanese.speech.JapaneseSpeech
import io.github.danielbolivar.learnjapanese.speech.SpeechAvailability
import io.github.danielbolivar.learnjapanese.update.AppUpdater

class MainActivity : ComponentActivity() {
    override fun onStart() {
        super.onStart()
        // Coming back to the app is a good moment to look for a newer version.
        (application as LearnJapaneseApp).checkForUpdates()
        (application as LearnJapaneseApp).syncAudio()
    }

    override fun onStop() {
        super.onStop()
        // Updates install when the learner leaves the app, never in the middle of a lesson.
        // Only when Android installs without asking; otherwise Home offers the update and installs it on a tap.
        if (!isChangingConfigurations) {
            val updater = (application as LearnJapaneseApp).updater ?: return
            Thread { if (updater.canUpdateSilently()) updater.installIfReady() }.start()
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
                val model: LessonViewModel = viewModel(factory = viewModelFactory { initializer { LessonViewModel(app.engine, placementOffer = PlacementPrefs(app)) } })
                App(model, choice, onThemeChange = app.themeSettings::set, store = app.learnerStore)
            }
        }
    }
}

@Composable
private fun App(model: LessonViewModel, choice: ThemeChoice, onThemeChange: (ThemeChoice) -> Unit, store: DeviceLearnerStore) {
    val context = LocalContext.current
    val player = remember { SentencePlayer(context) }
    DisposableEffect(player) { onDispose { player.release() } }
    val screen by model.screen.collectAsStateWithLifecycle()
    // The streak is counted by the phone's local calendar date: look again on return and right after midnight.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                model.refreshToday()
                delay(untilNextLocalDay(ZonedDateTime.now()).toMillis())
            }
        }
    }
    val lookup by model.lookup.collectAsStateWithLifecycle()
    // Settings pages sit on top of whatever the lesson flow shows; saved so a language change keeps them open.
    var page by rememberSaveable { mutableStateOf(Page.None) }
    // The podcast player outlives its screens: the episode keeps playing in the background.
    val podcast = remember { PodcastPlayer(context) }
    DisposableEffect(podcast) { onDispose { podcast.release() } }
    var episodeId by rememberSaveable { mutableStateOf<String?>(null) }
    // The episode whose listening questions are showing, after it played to the end.
    var quizEpisodeId by rememberSaveable { mutableStateOf<String?>(null) }
    // The hands-free session being played, and whether its screen is open.
    var handsFree by remember { mutableStateOf<Episode?>(null) }
    var handsFreeOpen by rememberSaveable { mutableStateOf(false) }
    var handsFreeLoading by remember { mutableStateOf(false) }
    // The reading practice session showing, if any.
    var reading by remember { mutableStateOf<List<ReadingItem>?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (page) {
            Page.Podcast -> {
                var episodes by remember { mutableStateOf<List<EpisodeStatus>?>(null) }
                LaunchedEffect(Unit) { episodes = model.episodes() }
                val openStatus = episodes?.firstOrNull { it.episode.id.value == episodeId }
                val open = openStatus?.episode
                val session = handsFree
                val readingItems = reading
                if (readingItems != null) {
                    val close = { player.stop(); reading = null }
                    BackHandler(onBack = close)
                    ReadingScreen(readingItems, onPlay = { player.play(it) }, onBack = close, modifier = modifier)
                } else if (handsFreeOpen && session != null) {
                    val state by podcast.state.collectAsStateWithLifecycle()
                    BackHandler { handsFreeOpen = false }
                    HandsFreeScreen(
                        session,
                        state,
                        onToggle = {
                            if (state.episode == session.id) podcast.toggle()
                            else podcast.play(session, context.getString(R.string.hands_free_title), onFinished = model::finishEpisode)
                        },
                        onNext = podcast::next,
                        onBack = { handsFreeOpen = false },
                        modifier = modifier,
                    )
                } else if (open != null && open.dialogue) {
                    val speech = remember { JapaneseSpeech(context) }
                    var availability by remember { mutableStateOf<SpeechAvailability?>(null) }
                    LaunchedEffect(Unit) { availability = speech.availability() }
                    val close = { player.stop(); episodeId = null }
                    BackHandler(onBack = close)
                    DialogueScreen(
                        open,
                        speech = speech,
                        availability = availability,
                        score = model::scoreDialogueLine,
                        play = { audio, onDone -> player.play(audio, onDone = onDone) },
                        // Going through a dialogue counts for the streak, like an episode.
                        onFinished = model::finishEpisode,
                        onBack = close,
                        modifier = modifier,
                    )
                } else if (open != null && quizEpisodeId == open.id.value && open.questions.isNotEmpty()) {
                    BackHandler { quizEpisodeId = null; episodeId = null }
                    EpisodeQuizScreen(
                        open,
                        onListenAgain = { quizEpisodeId = null; podcast.seekToLine(0) },
                        onDone = { quizEpisodeId = null; episodeId = null },
                        modifier = modifier,
                    )
                } else if (open != null) {
                    val state by podcast.state.collectAsStateWithLifecycle()
                    val language = appLanguage()
                    // Finishing counts for the streak, then the listening questions come.
                    val finished = { model.finishEpisode(); quizEpisodeId = open.id.value }
                    BackHandler { episodeId = null }
                    LaunchedEffect(open.id) {
                        // With questions to read first, the learner starts it; otherwise it plays right away.
                        if (state.episode != open.id && open.questions.isEmpty()) {
                            podcast.play(open, open.titles[language].orEmpty(), onFinished = finished)
                        }
                    }
                    EpisodeScreen(
                        open,
                        openStatus.newWords,
                        state,
                        onToggle = {
                            if (state.episode == open.id) podcast.toggle()
                            else podcast.play(open, open.titles[language].orEmpty(), onFinished = finished)
                        },
                        onPrevious = podcast::previous,
                        onNext = podcast::next,
                        onLine = podcast::seekToLine,
                        onBack = { episodeId = null },
                        modifier = modifier,
                    )
                } else {
                    BackHandler { page = Page.None; model.goHome() }
                    val language = appLanguage()
                    PodcastScreen(
                        episodes,
                        onOpen = {
                            player.stop()
                            // A dialogue needs quiet: the learner speaks.
                            if (it.dialogue) podcast.pause()
                            episodeId = it.id.value
                        },
                        onBack = { page = Page.None; model.goHome() },
                        modifier = modifier,
                        handsFreeLoading = handsFreeLoading,
                        onReading = {
                            player.stop()
                            scope.launch {
                                val items = model.readingItems(language)
                                if (items.isEmpty()) Toast.makeText(context, R.string.reading_empty, Toast.LENGTH_LONG).show()
                                else reading = items
                            }
                        },
                        onHandsFree = {
                            player.stop()
                            handsFreeLoading = true
                            scope.launch {
                                val sentences = model.handsFreeSentences()
                                if (sentences.isEmpty()) {
                                    Toast.makeText(context, R.string.hands_free_empty, Toast.LENGTH_LONG).show()
                                } else {
                                    val title = context.getString(R.string.hands_free_title)
                                    val made = HandsFree.prepare(context, sentences, language, title)
                                    handsFree = made
                                    handsFreeOpen = true
                                    // Finishing a hands-free review counts for the streak, like an episode.
                                    podcast.play(made, title, onFinished = model::finishEpisode)
                                }
                                handsFreeLoading = false
                            }
                        },
                    )
                }
                return@Scaffold
            }
            Page.SpeechTest -> {
                BackHandler { page = Page.Settings }
                SpeechTestScreen(onBack = { page = Page.Settings }, modifier = modifier)
                return@Scaffold
            }
            Page.Sources -> {
                BackHandler { page = Page.Settings }
                SourcesScreen(onBack = { page = Page.Settings }, modifier = modifier)
                return@Scaffold
            }
            Page.Colors -> {
                BackHandler { page = Page.Settings }
                ColorsScreen(choice, onChange = onThemeChange, onBack = { page = Page.Settings }, modifier = modifier)
                return@Scaffold
            }
            Page.Settings -> {
                BackHandler { page = Page.None }
                var language by remember { mutableStateOf(AppLanguage.current(context)) }
                val reminders = remember { ReminderSettings(context) }
                var reminder by remember { mutableStateOf(reminders.get()) }
                SettingsScreen(
                    reminder = reminder,
                    onReminderChange = {
                        reminder = it
                        reminders.set(it)
                        DailyReminder.schedule(context)
                    },
                    language = language,
                    onLanguageChange = { language = it; AppLanguage.set(context, it) },
                    onOpenColors = { page = Page.Colors },
                    onOpenSpeechTest = { page = Page.SpeechTest },
                    onOpenSources = { page = Page.Sources },
                    progress = { ProgressSection(store, onImported = model::goHome) },
                    onBack = { page = Page.None },
                    modifier = modifier,
                )
                return@Scaffold
            }
            Page.None -> Unit
        }
        when (val s = screen) {
            is Screen.Home -> {
                val confirmation by AppUpdater.confirmation.collectAsStateWithLifecycle()
                val downloadedUpdate by AppUpdater.ready.collectAsStateWithLifecycle()
                val audioDownload by AudioPacks.progress.collectAsStateWithLifecycle()
                var updateAsked by remember { mutableStateOf(false) }
                // After a tap, Android's confirmation opens as soon as the install session asks for it.
                LaunchedEffect(confirmation, updateAsked) {
                    val intent = confirmation
                    if (updateAsked && intent != null) {
                        updateAsked = false
                        context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                HomeScreen(
                    s,
                    onContinue = model::startLesson,
                    onOpenSettings = { page = Page.Settings },
                    onOpenPodcast = { page = Page.Podcast },
                    onOpenProgress = model::openProgress,
                    updateReady = confirmation != null || downloadedUpdate,
                    audioDownload = audioDownload,
                    onUpdate = {
                        val intent = confirmation
                        if (intent != null) {
                            context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                        } else {
                            updateAsked = true
                            (context.applicationContext as LearnJapaneseApp).updater?.let { updater -> Thread { updater.installIfReady() }.start() }
                        }
                    },
                    modifier = modifier,
                )
            }
            is Screen.Lesson -> {
                val produce = s.item.exercise?.productive == true
                // Each sentence plays on its own, before any text is shown; Build it and Say it play it only
                // once answered, since hearing it first would give the answer away.
                LaunchedEffect(s.item.sentence.id, s.index, s.revealed) {
                    if (s.revealed == produce) player.play(s.item.sentence.audio, pace = s.item.pace)
                }
                val speech = remember { JapaneseSpeech(context) }
                var availability by remember { mutableStateOf<SpeechAvailability?>(null) }
                LaunchedEffect(Unit) { availability = speech.availability() }
                BackHandler { player.stop(); model.goHome() }
                LessonScreen(
                    state = s,
                    onReplay = { player.play(s.item.sentence.audio, pace = s.item.pace) },
                    onSlow = { player.play(s.item.sentence.slowAudio, slow = true) },
                    onPick = model::pick,
                    onNext = model::next,
                    onPickWord = model::pickWord,
                    onBuild = model::build,
                    onSaid = model::sayIt,
                    onCantSpeak = { speech.release(); model.cantSpeakInLesson() },
                    speech = speech,
                    speechAvailability = availability,
                    onClose = { player.stop(); model.goHome() },
                    modifier = modifier,
                    onLookUp = model::lookUp,
                )
                lookup?.let { found ->
                    DictionarySheet(found, onPlay = { player.play(it) }, onDismiss = model::closeLookup)
                }
            }
            is Screen.Repeat -> {
                val speech = remember { JapaneseSpeech(context) }
                var availability by remember { mutableStateOf<SpeechAvailability?>(null) }
                LaunchedEffect(Unit) {
                    availability = speech.availability().also {
                        // Japanese is downloadable but missing: ask for it now, so the next lesson can listen.
                        if (it == SpeechAvailability.NeedsDownload) speech.downloadJapanese()
                    }
                }
                // Each sentence plays once more before the learner says it.
                LaunchedEffect(s.sentence.id) { player.play(s.sentence.audio) }
                BackHandler { player.stop(); model.goHome() }
                RepeatScreen(
                    state = s,
                    speech = speech,
                    availability = availability,
                    score = model::scoreRepeat,
                    onPlay = { player.play(s.sentence.audio) },
                    onNext = { player.stop(); model.nextRepeat() },
                    onCantSpeak = { player.stop(); model.cantSpeakNow() },
                    onClose = { player.stop(); model.goHome() },
                    modifier = modifier,
                )
            }
            is Screen.ProgressPage -> {
                BackHandler { model.goHome() }
                ProgressScreen(s, onBack = model::goHome, onStartStop = model::startStop, modifier = modifier)
            }
            Screen.Welcome -> WelcomeScreen(onTakeTest = model::takePlacementTest, onSkip = model::skipPlacement, modifier = modifier)
            is Screen.Placement -> {
                LaunchedEffect(s.sentence.id) { player.play(s.sentence.audio) }
                BackHandler { player.stop(); model.goHome() }
                PlacementScreen(
                    state = s,
                    onReplay = { player.play(s.sentence.audio) },
                    onAnswer = { player.stop(); model.answerPlacement(it) },
                    onClose = { player.stop(); model.goHome() },
                    modifier = modifier,
                )
            }
            is Screen.LessonDone -> LessonDoneScreen(
                s,
                onKeepGoing = model::keepGoing,
                onHome = model::goHome,
                onCheckIn = model::startCheckIn,
                modifier = modifier,
            )
        }
    }
}

/** The placement test is offered once, on first launch. */
private class PlacementPrefs(context: android.content.Context) : PlacementOffer {
    private val prefs = context.getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
    override fun pending() = !prefs.getBoolean("placement_offered", false)
    override fun done() = prefs.edit().putBoolean("placement_offered", true).apply()
}

/** Settings pages, shown over Home. */
private enum class Page { None, Settings, Colors, SpeechTest, Sources, Podcast }
