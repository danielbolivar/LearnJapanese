package io.github.danielbolivar.learnjapanese.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import io.github.danielbolivar.learnjapanese.engine.LessonItem
import io.github.danielbolivar.learnjapanese.engine.ItemKind
import io.github.danielbolivar.learnjapanese.engine.Path
import io.github.danielbolivar.learnjapanese.engine.Progress
import io.github.danielbolivar.learnjapanese.engine.Token
import io.github.danielbolivar.learnjapanese.engine.WordLookup
import io.github.danielbolivar.learnjapanese.engine.Word
import io.github.danielbolivar.learnjapanese.engine.WordId
import io.github.danielbolivar.learnjapanese.engine.Today
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

sealed interface Screen {
    /** [preview] is the next lesson, shown on the line before it starts; null while loading. */
    data class Home(
        val preview: List<LessonItem>? = null,
        val progress: Progress? = null,
        /** Streak and whether today is done; null while loading. */
        val today: Today? = null,
    ) : Screen {
        val allDone: Boolean get() = preview?.isEmpty() == true
    }
    data class Lesson(val items: List<LessonItem>, val index: Int, val revealed: Boolean) : Screen {
        val item: LessonItem get() = items[index]
    }
    /** Coverage, known words, streak history and the path; null fields while loading. */
    data class ProgressPage(
        val progress: Progress? = null,
        val path: Path? = null,
        val today: Today? = null,
    ) : Screen

    /** [nowKnown] is null until the last answer is saved and the known words are counted again. */
    data class LessonDone(
        val newWords: List<Word>,
        val reviews: Int,
        val nowKnown: List<Word>? = null,
        /** The streak after this lesson; null while it is being saved. */
        val today: Today? = null,
    ) : Screen
}

/** Thin state holder over the learning engine. The clock lives here, at the edge, never in the engine. */
class LessonViewModel(
    private val engine: Deferred<LearningEngine>,
    private val now: () -> Instant = Instant::now,
) : ViewModel() {
    private val _screen = MutableStateFlow<Screen>(Screen.Home())
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _lookup = MutableStateFlow<WordLookup?>(null)

    /** The word open in the dictionary sheet, if any. */
    val lookup: StateFlow<WordLookup?> = _lookup.asStateFlow()

    /** The last answer still being saved; Home waits for it so its preview is up to date. */
    private var saving: Job? = null

    /** Words known when the current lesson started, to tell which ones became known during it. */
    private var knownAtStart: Deferred<Set<WordId>>? = null

    init {
        loadHome()
    }

    private fun loadHome() {
        _screen.value = Screen.Home()
        viewModelScope.launch {
            saving?.join()
            val (lesson, progress) = withContext(Dispatchers.IO) {
                val e = engine.await()
                e.nextLesson(now()) to e.progress()
            }
            val today = withContext(Dispatchers.IO) { engine.await().today(now(), ZoneId.systemDefault()) }
            if (_screen.value is Screen.Home) _screen.value = Screen.Home(preview = lesson.items, progress = progress, today = today)
        }
    }

    fun startLesson() {
        val home = _screen.value as? Screen.Home ?: return
        val items = home.preview ?: return
        begin(items)
    }

    /** From the end-of-lesson screen straight into the next lesson; Home if there is nothing left. */
    fun keepGoing() {
        if (_screen.value !is Screen.LessonDone) return
        _screen.value = Screen.Home()
        viewModelScope.launch {
            saving?.join()
            val (lesson, progress) = withContext(Dispatchers.IO) {
                val e = engine.await()
                e.nextLesson(now()) to e.progress()
            }
            if (_screen.value !is Screen.Home) return@launch
            if (lesson.items.isEmpty()) {
                val today = withContext(Dispatchers.IO) { engine.await().today(now(), ZoneId.systemDefault()) }
                _screen.value = Screen.Home(preview = lesson.items, progress = progress, today = today)
            } else {
                begin(lesson.items)
            }
        }
    }

    fun openProgress() {
        if (_screen.value !is Screen.Home) return
        _screen.value = Screen.ProgressPage()
        viewModelScope.launch {
            saving?.join()
            val loaded = withContext(Dispatchers.IO) {
                val e = engine.await()
                Screen.ProgressPage(e.progress(), e.path(), e.today(now(), ZoneId.systemDefault()))
            }
            if (_screen.value is Screen.ProgressPage) _screen.value = loaded
        }
    }

    /** Starts any stop on the path, ahead or behind: nothing is locked. */
    fun startStop(index: Int) {
        if (_screen.value !is Screen.ProgressPage) return
        viewModelScope.launch {
            saving?.join()
            val lesson = withContext(Dispatchers.IO) { engine.await().lessonAt(index, now()) }
            if (_screen.value is Screen.ProgressPage) begin(lesson.items)
        }
    }

    private fun begin(items: List<LessonItem>) {
        if (items.isEmpty()) return
        val previous = saving
        knownAtStart = viewModelScope.async(Dispatchers.IO) {
            previous?.join()
            engine.await().knownWords()
        }
        _screen.value = Screen.Lesson(items, index = 0, revealed = false)
    }

    fun reveal() {
        val lesson = _screen.value as? Screen.Lesson ?: return
        _screen.value = lesson.copy(revealed = true)
    }

    fun answer(answer: Answer) {
        val lesson = _screen.value as? Screen.Lesson ?: return
        if (!lesson.revealed) return
        val sentenceId = lesson.item.sentence.id
        val at = now()
        // Each answer is saved as soon as it is given, so leaving midway loses nothing.
        val previous = saving
        saving = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().recordAnswer(sentenceId, answer, at)
        }
        _lookup.value = null
        val next = lesson.index + 1
        if (next < lesson.items.size) {
            _screen.value = lesson.copy(index = next, revealed = false)
        } else {
            finished(lesson.items, at)
        }
    }

    /** Saves the finished lesson after its answers, then shows the words now known and the streak it leads to. */
    private fun finished(items: List<LessonItem>, at: Instant) {
        val done = Screen.LessonDone(
            newWords = items.filter { it.kind == ItemKind.New }.map { it.word },
            reviews = items.count { it.kind == ItemKind.Review },
        )
        _screen.value = done
        val before = knownAtStart
        val zone = ZoneId.systemDefault()
        val previous = saving
        val finishing = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().finishLesson(at, zone)
        }
        saving = finishing
        viewModelScope.launch {
            finishing.join()
            val (nowKnown, today) = withContext(Dispatchers.IO) {
                val e = engine.await()
                val known = e.knownWords() - (before?.await() ?: emptySet())
                // Words of this lesson, in the order they were heard.
                items.map { it.word }.distinct().filter { it.id in known } to e.today(now(), zone)
            }
            if (_screen.value == done) _screen.value = done.copy(nowKnown = nowKnown, today = today)
        }
    }

    /** Opens the dictionary sheet for a tapped word of the revealed sentence. */
    fun lookUp(token: Token) {
        viewModelScope.launch {
            saving?.join()
            val found = withContext(Dispatchers.IO) { engine.await().lookUp(token) }
            if (_screen.value is Screen.Lesson) _lookup.value = found
        }
    }

    fun closeLookup() {
        _lookup.value = null
    }

    fun goHome() {
        _lookup.value = null
        loadHome()
    }
}
