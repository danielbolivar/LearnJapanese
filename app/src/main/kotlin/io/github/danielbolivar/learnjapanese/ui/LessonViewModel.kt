package io.github.danielbolivar.learnjapanese.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import io.github.danielbolivar.learnjapanese.engine.LessonItem
import io.github.danielbolivar.learnjapanese.engine.Progress
import io.github.danielbolivar.learnjapanese.engine.Token
import io.github.danielbolivar.learnjapanese.engine.WordLookup
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

sealed interface Screen {
    /** [preview] is the next lesson, shown on the line before it starts; null while loading. */
    data class Home(
        val preview: List<LessonItem>? = null,
        val progress: Progress? = null,
    ) : Screen {
        val allDone: Boolean get() = preview?.isEmpty() == true
    }
    data class Lesson(val items: List<LessonItem>, val index: Int, val revealed: Boolean) : Screen {
        val item: LessonItem get() = items[index]
    }
    data class LessonDone(val newWords: Int) : Screen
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
            if (_screen.value is Screen.Home) _screen.value = Screen.Home(preview = lesson.items, progress = progress)
        }
    }

    fun startLesson() {
        val home = _screen.value as? Screen.Home ?: return
        val items = home.preview ?: return
        if (items.isEmpty()) return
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
        _screen.value = if (next < lesson.items.size) {
            lesson.copy(index = next, revealed = false)
        } else {
            Screen.LessonDone(newWords = lesson.items.size)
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
