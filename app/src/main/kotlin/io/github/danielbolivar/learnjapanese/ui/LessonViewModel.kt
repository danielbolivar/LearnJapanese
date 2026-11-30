package io.github.danielbolivar.learnjapanese.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import io.github.danielbolivar.learnjapanese.engine.LessonItem
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

sealed interface Screen {
    data class Home(val allDone: Boolean = false, val loading: Boolean = false) : Screen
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

    fun startLesson() {
        _screen.value = Screen.Home(loading = true)
        viewModelScope.launch {
            val lesson = withContext(Dispatchers.IO) { engine.await().nextLesson(now()) }
            _screen.value = if (lesson.items.isEmpty()) {
                Screen.Home(allDone = true)
            } else {
                Screen.Lesson(lesson.items, index = 0, revealed = false)
            }
        }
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
        viewModelScope.launch(Dispatchers.IO) { engine.await().recordAnswer(sentenceId, answer, at) }
        val next = lesson.index + 1
        _screen.value = if (next < lesson.items.size) {
            lesson.copy(index = next, revealed = false)
        } else {
            Screen.LessonDone(newWords = lesson.items.size)
        }
    }

    fun goHome() {
        _screen.value = Screen.Home()
    }
}
