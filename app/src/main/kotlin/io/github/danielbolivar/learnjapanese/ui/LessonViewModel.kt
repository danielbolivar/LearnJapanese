package io.github.danielbolivar.learnjapanese.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.danielbolivar.learnjapanese.engine.ConjugatedForm
import io.github.danielbolivar.learnjapanese.engine.Answer
import io.github.danielbolivar.learnjapanese.engine.LearningEngine
import io.github.danielbolivar.learnjapanese.engine.LessonItem
import io.github.danielbolivar.learnjapanese.engine.MeaningCheck
import io.github.danielbolivar.learnjapanese.engine.Exercise
import io.github.danielbolivar.learnjapanese.engine.ExerciseResult
import io.github.danielbolivar.learnjapanese.engine.ExerciseKind
import io.github.danielbolivar.learnjapanese.engine.RepeatVerdict
import io.github.danielbolivar.learnjapanese.engine.ItemKind
import io.github.danielbolivar.learnjapanese.engine.Path
import io.github.danielbolivar.learnjapanese.engine.PlacementTest
import io.github.danielbolivar.learnjapanese.engine.Progress
import io.github.danielbolivar.learnjapanese.engine.RepeatScore
import io.github.danielbolivar.learnjapanese.engine.Sentence
import io.github.danielbolivar.learnjapanese.engine.Token
import io.github.danielbolivar.learnjapanese.engine.WordLookup
import io.github.danielbolivar.learnjapanese.engine.Word
import io.github.danielbolivar.learnjapanese.engine.WordId
import io.github.danielbolivar.learnjapanese.engine.Today
import io.github.danielbolivar.learnjapanese.engine.EpisodeLine
import io.github.danielbolivar.learnjapanese.engine.ReadingItem
import io.github.danielbolivar.learnjapanese.engine.EpisodeStatus
import io.github.danielbolivar.learnjapanese.engine.ListeningCheck
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

sealed interface Screen {
    /** First launch: take the placement test, or start from zero. */
    data object Welcome : Screen

    /** One sentence of the placement test: audio only, the learner says whether they understood it. */
    data class Placement(val sentence: Sentence, val number: Int) : Screen

    /** [preview] is the next lesson, shown on the line before it starts; null while loading. */
    data class Home(
        val preview: List<LessonItem>? = null,
        val progress: Progress? = null,
        /** Streak and whether today is done; null while loading. */
        val today: Today? = null,
        /** Sentences of the next lesson to say out loud at its end. */
        val repeats: List<Sentence> = emptyList(),
    ) : Screen {
        val allDone: Boolean get() = preview?.isEmpty() == true
    }
    /**
     * One sentence of a lesson: heard first, then the meaning check ([check], null while it loads), then
     * revealed. [picked] is the translation the learner chose, null if they said they didn't know.
     */
    data class Lesson(
        val items: List<LessonItem>,
        val index: Int,
        val revealed: Boolean,
        val check: MeaningCheck? = null,
        val picked: Sentence? = null,
        /** The exercise of an item that has one ([LessonItem.exercise]); null while it loads. */
        val exercise: Exercise? = null,
        /** The option picked in [exercise]; null until answered, or if the learner didn't know. */
        val pickedWord: Word? = null,
        /** How a Build it or Say it went, once answered. */
        val produced: Boolean? = null,
        /** What the phone heard in a Say it. */
        val heard: String? = null,
        /** The item's grammar notes are showing; the sentence plays once they are read. */
        val noteOpen: Boolean = false,
        /** The item's word as it is conjugated in the sentence (見ました for 見る); null when plain or loading. */
        val form: ConjugatedForm? = null,
    ) : Screen {
        val item: LessonItem get() = items[index]

        /** Whether the meaning check or the exercise was answered right; only meaningful once [revealed]. */
        val right: Boolean
            get() = produced ?: if (item.exercise != null) pickedWord?.id == item.word.id else picked?.id == item.sentence.id
    }
    /** The end of a lesson: say a few of its sentences out loud. Practice only; it can always be skipped. */
    data class Repeat(val sentences: List<Sentence>, val index: Int, val lessonItems: List<LessonItem>) : Screen {
        val sentence: Sentence get() = sentences[index]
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
        /** A listening check-in is due: offered here, after a lesson, never in the way of one. */
        val checkInDue: Boolean = false,
        /** The check-in just finished, if this was one, and the one before it to compare with. */
        val checkIn: ListeningCheck? = null,
        val previousCheckIn: ListeningCheck? = null,
    ) : Screen
}

/** Thin state holder over the learning engine. The clock lives here, at the edge, never in the engine. */
/** Whether the placement test still has to be offered (first launch only). */
interface PlacementOffer {
    fun pending(): Boolean
    fun done()

    companion object {
        val None = object : PlacementOffer {
            override fun pending() = false
            override fun done() = Unit
        }
    }
}

class LessonViewModel(
    private val engine: Deferred<LearningEngine>,
    private val now: () -> Instant = Instant::now,
    private val placementOffer: PlacementOffer = PlacementOffer.None,
) : ViewModel() {
    private val _screen = MutableStateFlow<Screen>(Screen.Home())
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    /** The sentences the current lesson ends with, to repeat out loud. */
    private var repeats: List<Sentence> = emptyList()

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
            if (_screen.value is Screen.Home && progress.wordsHeard == 0 && placementOffer.pending()) {
                _screen.value = Screen.Welcome
                return@launch
            }
            if (_screen.value is Screen.Home) {
                _screen.value = Screen.Home(preview = lesson.items, progress = progress, today = today, repeats = lesson.repeats)
            }
        }
    }

    private var placement: PlacementTest? = null
    private var placementAsked = 0

    fun takePlacementTest() {
        if (_screen.value != Screen.Welcome) return
        viewModelScope.launch {
            val test = withContext(Dispatchers.Default) { engine.await().placementTest() }
            placement = test
            placementAsked = 0
            showNextPlacementSentence()
        }
    }

    fun answerPlacement(understood: Boolean) {
        if (_screen.value !is Screen.Placement) return
        placement?.answer(understood)
        showNextPlacementSentence()
    }

    /** Starts from zero: no test, straight into the first lesson. */
    fun skipPlacement() {
        if (_screen.value != Screen.Welcome) return
        startAfterPlacement(0)
    }

    private fun showNextPlacementSentence() {
        val test = placement ?: return
        val sentence = test.next()
        if (sentence == null) {
            startAfterPlacement(test.wordsPlaced)
        } else {
            placementAsked++
            _screen.value = Screen.Placement(sentence, placementAsked)
        }
    }

    /** Applies the placement and starts the first lesson right away. */
    private fun startAfterPlacement(wordsPlaced: Int) {
        placement = null
        _screen.value = Screen.Home()
        viewModelScope.launch {
            val lesson = withContext(Dispatchers.IO) {
                val e = engine.await()
                e.applyPlacement(wordsPlaced, now())
                placementOffer.done()
                e.nextLesson(now())
            }
            if (_screen.value !is Screen.Home) return@launch
            if (lesson.items.isEmpty()) loadHome() else begin(lesson.items, lesson.repeats)
        }
    }

    fun startLesson() {
        val home = _screen.value as? Screen.Home ?: return
        val items = home.preview ?: return
        begin(items, home.repeats)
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
                begin(lesson.items, lesson.repeats)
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
            if (_screen.value is Screen.ProgressPage) begin(lesson.items, lesson.repeats)
        }
    }

    /** Whether the running lesson is a listening check-in, and how many of its sentences were understood. */
    private var inCheckIn = false
    private var checkInRight = 0

    /** From the end-of-lesson screen into a listening check-in. */
    fun startCheckIn() {
        if (_screen.value !is Screen.LessonDone) return
        viewModelScope.launch {
            saving?.join()
            val check = withContext(Dispatchers.IO) { engine.await().listeningCheck(now()) }
            if (_screen.value !is Screen.LessonDone || check.items.isEmpty()) return@launch
            begin(check.items, emptyList())
            inCheckIn = true
        }
    }

    private fun begin(items: List<LessonItem>, repeats: List<Sentence>) {
        if (items.isEmpty()) return
        inCheckIn = false
        checkInRight = 0
        this.repeats = repeats
        val previous = saving
        knownAtStart = viewModelScope.async(Dispatchers.IO) {
            previous?.join()
            engine.await().knownWords()
        }
        show(Screen.Lesson(items, index = 0, revealed = false))
    }

    /** Shows a sentence of the lesson and loads its exercise, or its meaning check. */
    private fun show(lesson: Screen.Lesson, notes: Boolean = true) {
        _screen.value = lesson.copy(noteOpen = notes && lesson.item.notes.isNotEmpty())
        val item = lesson.item
        viewModelScope.launch {
            val kind = item.exercise
            val e = engine.await()
            val loaded = withContext(Dispatchers.IO) {
                saving?.join()
                if (kind != null) e.exercise(kind, item.sentence.id, item.word.id) else e.meaningCheck(item.sentence.id)
            }
            val form = withContext(Dispatchers.Default) { e.formOf(item.sentence, item.word.id) }
            val current = _screen.value as? Screen.Lesson ?: return@launch
            if (current.items !== lesson.items || current.index != lesson.index) return@launch
            _screen.value = when (loaded) {
                is Exercise -> current.copy(exercise = loaded, form = form)
                is MeaningCheck -> current.copy(check = loaded, form = form)
                else -> current.copy(form = form)
            }
        }
    }

    /** The learner read the grammar notes before the sentence: they are saved as read, and the sentence plays. */
    fun readNotes() {
        val lesson = _screen.value as? Screen.Lesson ?: return
        if (!lesson.noteOpen) return
        val points = lesson.item.notes
        val at = now()
        val previous = saving
        saving = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().recordGrammarNotes(points, at)
        }
        _screen.value = lesson.copy(noteOpen = false)
    }

    /** The learner picked [word] in the item's exercise, or said they don't know (null). Graded and saved. */
    fun pickWord(word: Word?) {
        val lesson = _screen.value as? Screen.Lesson ?: return
        val exercise = lesson.exercise ?: return
        if (lesson.revealed) return
        val result = ExerciseResult(exercise.kind, exercise.sentence.id, exercise.target.id, word != null && exercise.isRight(word), now())
        val previous = saving
        saving = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().recordExercise(result)
        }
        _screen.value = lesson.copy(revealed = true, pickedWord = word)
    }

    /** The learner built [built] (tile surfaces in order) in a Build it. */
    fun build(built: List<String>) {
        val lesson = _screen.value as? Screen.Lesson ?: return
        val exercise = lesson.exercise ?: return
        if (lesson.revealed) return
        recordProduced(lesson, exercise, exercise.isRight(built), heard = null)
    }

    /** What the phone heard in a Say it ([transcripts], its alternatives); Good and Close count as right. */
    fun sayIt(transcripts: List<String>) {
        val lesson = _screen.value as? Screen.Lesson ?: return
        val exercise = lesson.exercise ?: return
        if (lesson.revealed) return
        viewModelScope.launch {
            val score = withContext(Dispatchers.Default) { engine.await().scoreSayIt(exercise, transcripts) }
            val current = _screen.value as? Screen.Lesson ?: return@launch
            if (current.exercise !== exercise || current.revealed) return@launch
            recordProduced(current, exercise, score.verdict != RepeatVerdict.TryAgain, heard = transcripts.firstOrNull().orEmpty())
        }
    }

    private fun recordProduced(lesson: Screen.Lesson, exercise: Exercise, right: Boolean, heard: String?) {
        val result = ExerciseResult(exercise.kind, exercise.sentence.id, exercise.target.id, right, now())
        val previous = saving
        saving = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().recordExercise(result)
        }
        _screen.value = lesson.copy(revealed = true, produced = right, heard = heard)
    }

    /**
     * The learner can't speak right now (or the phone can't listen): every Say it left in this lesson becomes a
     * Build it, and the lesson ends without Repeat.
     */
    fun cantSpeakInLesson() {
        val lesson = _screen.value as? Screen.Lesson ?: return
        repeats = emptyList()
        val items = lesson.items.mapIndexed { i, item ->
            if (i >= lesson.index && item.exercise == ExerciseKind.SayIt) item.copy(exercise = ExerciseKind.BuildIt) else item
        }
        if (items == lesson.items) return
        val current = items[lesson.index].exercise != lesson.item.exercise
        val updated = lesson.copy(items = items)
        if (current && !lesson.revealed) show(updated.copy(exercise = null), notes = false) else _screen.value = updated
    }

    /**
     * The learner picked what the sentence meant ([picked]), or said they don't know (null). The app grades it:
     * the right translation is Understood, anything else Didn't understand. Then the sentence is revealed.
     */
    fun pick(picked: Sentence?) {
        val lesson = _screen.value as? Screen.Lesson ?: return
        val check = lesson.check ?: return
        if (lesson.revealed) return
        val answer = if (picked == null) Answer.NotUnderstood else check.answerFor(picked)
        if (inCheckIn && answer == Answer.Understood) checkInRight++
        val sentenceId = lesson.item.sentence.id
        val at = now()
        // Each answer is saved as soon as it is given, so leaving midway loses nothing.
        val previous = saving
        saving = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().recordAnswer(sentenceId, answer, at)
        }
        _screen.value = lesson.copy(revealed = true, picked = picked)
    }

    /** On from a revealed sentence to the next one, or to the end of the lesson. */
    fun next() {
        val lesson = _screen.value as? Screen.Lesson ?: return
        if (!lesson.revealed) return
        val at = now()
        _lookup.value = null
        val next = lesson.index + 1
        if (next < lesson.items.size) {
            show(lesson.copy(index = next, revealed = false, check = null, picked = null, exercise = null, pickedWord = null, produced = null, heard = null, form = null))
        } else {
            // The lesson counts as finished once every sentence is answered: Repeat is never a gate,
            // so leaving during it keeps the day done.
            finishing = saveFinish(at)
            if (inCheckIn) {
                val result = ListeningCheck(at, checkInRight, lesson.items.size)
                inCheckIn = false
                val previous = saving
                saving = viewModelScope.launch(Dispatchers.IO) {
                    previous?.join()
                    engine.await().recordListeningCheck(result)
                }
                finishing = saving
                showDone(lesson.items, checkIn = result)
            } else if (repeats.isNotEmpty()) {
                _screen.value = Screen.Repeat(repeats, index = 0, lessonItems = lesson.items)
            } else {
                showDone(lesson.items)
            }
        }
    }

    /** The finished lesson being saved, after its answers. */
    private var finishing: Job? = null

    /** Saves the lesson as finished at [at], after its answers. */
    private fun saveFinish(at: Instant): Job {
        val zone = ZoneId.systemDefault()
        val previous = saving
        val job = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().finishLesson(at, zone)
        }
        saving = job
        return job
    }

    /** Shows the end of the lesson, then the words now known and the streak, once the lesson is saved. */
    private fun showDone(items: List<LessonItem>, checkIn: ListeningCheck? = null) {
        val done = Screen.LessonDone(
            newWords = items.filter { it.kind == ItemKind.New }.map { it.word },
            reviews = if (checkIn != null) 0 else items.count { it.kind == ItemKind.Review },
            checkIn = checkIn,
        )
        _screen.value = done
        val before = knownAtStart
        val zone = ZoneId.systemDefault()
        val saved = finishing
        viewModelScope.launch {
            saved?.join()
            val loaded = withContext(Dispatchers.IO) {
                val e = engine.await()
                val known = e.knownWords() - (before?.await() ?: emptySet())
                val checks = e.listeningChecks()
                done.copy(
                    // Words of this lesson, in the order they were heard.
                    nowKnown = items.map { it.word }.distinct().filter { it.id in known },
                    today = e.today(now(), zone),
                    checkInDue = checkIn == null && e.listeningCheckDue(now()),
                    previousCheckIn = if (checkIn != null) checks.dropLast(1).lastOrNull() else null,
                )
            }
            if (_screen.value == done) _screen.value = loaded
        }
    }

    /** On to the next sentence to repeat, whether or not the learner said this one. */
    fun nextRepeat() {
        val repeat = _screen.value as? Screen.Repeat ?: return
        val next = repeat.index + 1
        if (next < repeat.sentences.size) _screen.value = repeat.copy(index = next) else showDone(repeat.lessonItems)
    }

    /** The learner can't speak right now: the lesson ends without the remaining Repeat sentences. */
    fun cantSpeakNow() {
        val repeat = _screen.value as? Screen.Repeat ?: return
        showDone(repeat.lessonItems)
    }

    /** How close a Repeat attempt was; [transcripts] are the recognizer's alternatives. */
    suspend fun scoreRepeat(sentence: Sentence, transcripts: List<String>): RepeatScore =
        withContext(Dispatchers.Default) { engine.await().scoreRepeat(sentence.id, transcripts) }

    /** Opens the dictionary sheet for a tapped word of the revealed sentence. */
    fun lookUp(tokens: List<Token>, index: Int) {
        viewModelScope.launch {
            saving?.join()
            val found = withContext(Dispatchers.IO) { engine.await().lookUp(tokens, index) }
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

    /**
     * Looks at the streak again for the phone's current local date: the app came back to the front, the
     * date changed while it was open, or the time zone changed. Only Home and Progress show it live.
     */
    fun refreshToday() {
        if ((_screen.value as? Screen.Home)?.today == null && (_screen.value as? Screen.ProgressPage)?.today == null) return
        viewModelScope.launch {
            saving?.join()
            val today = withContext(Dispatchers.IO) { engine.await().today(now(), ZoneId.systemDefault()) }
            _screen.update { screen ->
                when {
                    screen is Screen.Home && screen.today != null -> screen.copy(today = today)
                    screen is Screen.ProgressPage && screen.today != null -> screen.copy(today = today)
                    else -> screen
                }
            }
        }
    }

    /** Podcast episodes with how much of each the learner can follow, easiest first. */
    suspend fun episodes(): List<EpisodeStatus> = withContext(Dispatchers.IO) { engine.await().episodes() }

    /** How close the learner's turn in a mini dialogue was; [transcripts] are the recognizer's alternatives. */
    suspend fun scoreDialogueLine(line: EpisodeLine, transcripts: List<String>): RepeatScore =
        withContext(Dispatchers.Default) { engine.await().scoreDialogueLine(line, transcripts) }

    /** A reading practice session, meanings in [language]; empty until enough words have been heard. */
    suspend fun readingItems(language: String): List<ReadingItem> = withContext(Dispatchers.IO) {
        saving?.join()
        engine.await().readingItems(language)
    }

    /** An episode played to the end counts as a finished lesson for the streak. */
    fun finishEpisode() {
        val at = now()
        val zone = ZoneId.systemDefault()
        val previous = saving
        saving = viewModelScope.launch(Dispatchers.IO) {
            previous?.join()
            engine.await().finishEpisode(at, zone)
        }
    }
}
