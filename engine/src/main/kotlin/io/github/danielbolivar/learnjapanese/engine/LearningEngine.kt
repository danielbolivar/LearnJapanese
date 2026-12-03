package io.github.danielbolivar.learnjapanese.engine

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.random.Random

/**
 * Why a sentence is in a lesson: to teach its [LessonItem.word] for the first time, to bring it back, or to
 * check a word taught earlier in the same lesson (a quick retrieval a few items later).
 */
enum class ItemKind { New, Review, Check }

/**
 * One sentence of a lesson. For [ItemKind.New] every other word in it has been heard already and [word]
 * is the new word; for [ItemKind.Review] [word] is the word that is due again.
 */
data class LessonItem(
    val sentence: Sentence,
    val word: Word,
    val kind: ItemKind = ItemKind.New,
    /** The exercise to do with [word] in [sentence]; null means listen and pass the meaning check. */
    val exercise: ExerciseKind? = null,
    /** A recent mistake relived: the same sentence and exercise that went wrong. */
    val relive: Boolean = false,
    /** Playback speed for [sentence]'s audio: 1 as recorded (slower than natural), more as its words grow strong. */
    val pace: Float = 1f,
    /** Grammar to explain in a short note before [sentence] plays: the first time the learner meets it. */
    val notes: List<GrammarPoint> = emptyList(),
)

/**
 * Reviews first, then new words, then [repeats]: sentences from those items to say out loud. Repeat is practice,
 * never a gate: the lesson is finished whether or not the learner repeats anything.
 */
data class Lesson(
    val items: List<LessonItem>,
    val repeats: List<Sentence> = items.filter { it.kind != ItemKind.Check }.takeLast(REPEATS_PER_LESSON).map { it.sentence },
    /** A listening check-in ([LearningEngine.listeningCheck]) rather than a lesson. */
    val checkIn: Boolean = false,
) {
    val newWords: List<Word> get() = items.filter { it.kind == ItemKind.New }.map { it.word }
    val reviews: Int get() = items.count { it.kind == ItemKind.Review }

    /** The learner can't speak right now: the rest of the lesson goes on without Repeat. */
    fun cantSpeakNow(): Lesson = copy(repeats = emptyList())
}

/** How many sentences a lesson ends with to repeat out loud. */
const val REPEATS_PER_LESSON = 3

/**
 * How far the learner has come: words already heard in an answered sentence and known words, out of the
 * whole course, and [coverage]: the share (0 to 1) of everyday spoken Japanese the known words make up.
 */
data class Progress(
    val wordsHeard: Int,
    val courseWords: Int,
    val knownWords: Int = 0,
    val coverage: Double = 0.0,
)

/**
 * All learning logic, behind a small interface. Time is always passed in; the engine has no clock.
 *
 * Each word has invisible FSRS memory, rebuilt from the answer log: answering a sentence reviews every
 * word in it. "Understood" counts as good for all of them; "Didn't understand" counts as again for the
 * words in it the learner doesn't know yet (or, if all are known, for the weakest one), and as good for the rest.
 *
 * Exercises ([exercise], [recordExercise]) grade only their target word: right is good, wrong is again.
 *
 * @param zone where "a different day" is measured for the known-word rule (the phone's time zone).
 * @param exerciseKinds the exercises the app can show. Due reviews become one of them, picked by how strong the
 *   word's memory is, and each new word is checked again a few items later. Empty: reviews are listened to.
 * @param knownNeedsProduction a known word must also have been recalled right in a productive exercise
 *   (Build it or Say it). Off until the app offers productive exercises.
 */
class LearningEngine(
    private val content: ContentSource,
    private val store: LearnerStore,
    private val maxNewWordsPerLesson: Int = 8,
    private val maxReviewsPerLesson: Int = 10,
    private val maxItemsPerLesson: Int = 15,
    private val zone: ZoneId = ZoneOffset.UTC,
    private val knownNeedsProduction: Boolean = false,
    private val exerciseKinds: Set<ExerciseKind> = emptySet(),
    private val mistakesPerLesson: Int = 0,
) {
    private val sentencesById by lazy { content.sentences().associateBy { it.id } }
    private val wordsById by lazy { content.words().associateBy { it.id } }
    private val repeatScorer by lazy { RepeatScorer(content) }
    private val dictionary = Dictionary(content)
    private val readingPractice by lazy { ReadingPractice(content, dictionary) }
    private val conjugations = Conjugations(content, dictionary)
    private val exerciseMaker = ExerciseMaker(content)
    private val grammarNotes = GrammarNotes(conjugations)

    fun nextLesson(at: Instant): Lesson {
        val memory = replay()
        val heard = memory.keys.toMutableSet()
        val used = mutableSetOf<SentenceId>()
        val items = mutableListOf<LessonItem>()

        // Recent mistakes open the lesson, relived as they happened; each comes back again at its end.
        val (relive, again) = mistakeRounds(memory, at, mistakesPerLesson, used)
        items += relive
        val mistaken = relive.mapTo(mutableSetOf()) { it.word.id }

        // Then due reviews, the most forgotten first.
        val due = memory.entries
            .filter { (id, m) -> id !in mistaken && m.isDue(at) }
            .sortedBy { (_, m) -> m.retrievability(at) }
        var reviews = 0
        for ((wordId, m) in due) {
            if (reviews == maxReviewsPerLesson) break
            val word = wordsById[wordId] ?: continue
            val sentence = reviewSentence(wordId, heard, used, m) ?: continue
            items += LessonItem(sentence, word, ItemKind.Review)
            used += sentence.id
            reviews++
        }

        // Then new words, in frequency order, each in a sentence where it is the only unheard word. Back after a
        // gap with reviews waiting, the lesson is only those reviews: short and familiar.
        val tuning = tuning()
        val newWordsToday = when {
            reviews > 0 && today(at, zone).welcomeBack -> 0
            tuning == Tuning.Easier -> maxOf(MIN_NEW_WORDS_WHEN_EASIER, maxNewWordsPerLesson - 1)
            else -> maxNewWordsPerLesson
        }
        var newWords = 0
        for (word in content.words().sortedBy { it.rank }) {
            if (newWords >= newWordsToday || items.size >= maxItemsPerLesson) break
            if (word.id in heard) continue
            val sentence = content.sentences().firstOrNull { it.id !in used && it.teachesOnly(word.id, heard) } ?: continue
            items += LessonItem(sentence, word, ItemKind.New)
            used += sentence.id
            heard += word.id
            newWords++
        }
        val lesson = (if (exerciseKinds.isEmpty()) items else withExercises(items, memory, used, tuning)) + again
        return Lesson(withNotes(lesson.map { it.copy(pace = paceFor(it, memory)) }))
    }

    /**
     * The native-speed ladder: a sentence whose words are all strong plays faster, up to just under natural
     * speed ([Pace]). New words, checks, relived mistakes and words that just went wrong stay at recorded pace.
     */
    private fun paceFor(item: LessonItem, memory: Map<WordId, WordState>): Float {
        if (item.kind != ItemKind.Review || item.relive) return 1f
        if (memory[item.word.id]?.failedLast != false) return 1f
        val weakest = item.sentence.wordIds.filter { it in wordsById }
            .minOfOrNull { memory[it]?.memory?.stability ?: 0.0 } ?: return 1f
        return Pace.forStability(weakest)
    }

    /**
     * Reviews become exercises picked by memory strength, reviews and new words alternate, and each new word comes
     * back as a [ItemKind.Check] [CHECK_GAP] items after it was taught.
     */
    private fun withExercises(
        items: List<LessonItem>,
        memory: Map<WordId, WordState>,
        used: MutableSet<SentenceId>,
        tuning: Tuning = Tuning.Normal,
    ): List<LessonItem> {
        val reviews = items.filter { it.kind == ItemKind.Review && !it.relive }
            .map { it.copy(exercise = available(stepFor(memory.getValue(it.word.id), tuning))) }
        val news = items.filter { it.kind == ItemKind.New }
        val mixed = items.filterTo(mutableListOf()) { it.relive }
        for (i in 0 until maxOf(reviews.size, news.size)) {
            reviews.getOrNull(i)?.let(mixed::add)
            news.getOrNull(i)?.let(mixed::add)
        }
        // Checks go in from the last new word back, so earlier positions don't move.
        news.withIndex().reversed().forEach { (n, item) ->
            // Words heard by the time of the check: before the lesson, plus this lesson's new words up to this one.
            val heard = memory.keys + news.take(n + 1).map { it.word.id }
            // Another sentence, in another voice when there is one, so the word is heard as said by someone else.
            val sentence = content.sentences()
                .filter { it.id !in used && item.word.id in it.wordIds && heard.containsAll(it.wordIds) }
                .minByOrNull { item.sentence.voice.isNotEmpty() && it.voice == item.sentence.voice }
                ?: item.sentence
            used += sentence.id
            val kind = available(if (n % 2 == 0) ExerciseKind.MeaningPick else ExerciseKind.FillGap)
            val at = minOf(mixed.indexOf(item) + 1 + CHECK_GAP, mixed.size)
            mixed.add(at, LessonItem(sentence, item.word, ItemKind.Check, kind))
        }
        return mixed
    }

    /** The exercise a word is ready for: the stronger its memory, the closer to producing it. */
    private fun stepFor(state: WordState, tuning: Tuning = Tuning.Normal): ExerciseKind {
        // Easier: a word needs a stronger memory before each harder step; harder: it climbs sooner.
        val stability = (state.memory?.stability ?: 0.0) / tuning.thresholdScale
        return when {
            state.failedLast || stability < 1.0 -> ExerciseKind.MeaningPick
            stability < 4.0 -> ExerciseKind.FillGap
            stability < 14.0 -> ExerciseKind.BuildIt
            else -> ExerciseKind.SayIt
        }
    }

    /**
     * How lessons should lean, from the share of recent answers that were right: aiming at about 85% right, where
     * practice is hard enough to teach and easy enough to succeed (Wilson et al. 2019; Bjork & Bjork 2011).
     */
    fun tuning(): Tuning {
        val recent = (store.answers().map { it.at to (it.answer == Answer.Understood) } +
            store.exerciseResults().map { it.at to it.right })
            .sortedBy { it.first }.takeLast(TUNING_WINDOW)
        if (recent.size < TUNING_MIN_ANSWERS) return Tuning.Normal
        val right = recent.count { it.second }.toDouble() / recent.size
        return when {
            right < TUNING_LOW -> Tuning.Easier
            right > TUNING_HIGH -> Tuning.Harder
            else -> Tuning.Normal
        }
    }

    /** [wanted] if the app offers it, else the hardest offered one below it, else the easiest offered. */
    private fun available(wanted: ExerciseKind): ExerciseKind =
        exerciseKinds.filter { it <= wanted }.maxOrNull() ?: exerciseKinds.min()

    /**
     * Words that went wrong in the last [MISTAKE_WINDOW_DAYS] days and haven't been answered right
     * [MISTAKE_CLEARED_AFTER] times since, the most recent mistake first. Older ones are left to spaced repetition.
     */
    fun mistakes(at: Instant): List<Word> = pendingMistakes(replay(), at).mapNotNull { (id, _) -> wordsById[id] }

    private fun pendingMistakes(memory: Map<WordId, WordState>, at: Instant): List<Pair<WordId, Mistake>> =
        memory.mapNotNull { (id, state) -> state.mistake?.let { id to it } }
            .filter { (_, m) -> daysBetween(m.at, at) <= MISTAKE_WINDOW_DAYS }
            .sortedByDescending { (_, m) -> m.at }

    /**
     * Up to [count] recent [mistakes], retrieved twice in a lesson with the answer shown after each try (retrieval
     * with feedback, spaced within the lesson): first the same sentence and exercise that went wrong ([relive][LessonItem.relive]),
     * then, at the end of the lesson, the word again in a different sentence the learner can follow
     * ([ItemKind.Check]). Recognition mistakes switch exercise the second time; production mistakes are produced again.
     */
    private fun mistakeRounds(
        memory: Map<WordId, WordState>,
        at: Instant,
        count: Int,
        used: MutableSet<SentenceId>,
    ): Pair<List<LessonItem>, List<LessonItem>> {
        if (count <= 0) return emptyList<LessonItem>() to emptyList()
        val pending = pendingMistakes(memory, at).mapNotNull { (id, mistake) ->
            val word = wordsById[id] ?: return@mapNotNull null
            val sentence = sentencesById[mistake.sentence]?.takeIf { it.id !in used } ?: return@mapNotNull null
            val kind = mistake.kind?.takeIf { exerciseKinds.isNotEmpty() }?.let(::available)
            LessonItem(sentence, word, ItemKind.Review, kind, relive = true) to mistake
        }.distinctBy { it.first.sentence.id }.take(count)
        pending.forEach { (item, _) -> used += item.sentence.id }
        val again = pending.map { (item, mistake) ->
            val sentence = reviewSentence(item.word.id, memory.keys, used, memory.getValue(item.word.id)) ?: item.sentence
            used += sentence.id
            val kind = when (mistake.kind) {
                null, ExerciseKind.FillGap -> ExerciseKind.MeaningPick
                ExerciseKind.MeaningPick -> ExerciseKind.FillGap
                else -> mistake.kind
            }
            LessonItem(sentence, item.word, ItemKind.Check, if (exerciseKinds.isEmpty()) null else available(kind))
        }
        return pending.map { it.first } to again
    }

    /** A fresh placement test over the path (see [PlacementTest]); pass its result to [applyPlacement]. */
    fun placementTest(): PlacementTest {
        val path = content.words().sortedBy { it.rank }
        val rank = path.associate { it.id to it.rank }
        // A word's teaching sentence: it is the rarest word in it, so a learner at that level knows the rest.
        val teaching = { word: Word ->
            content.sentences().firstOrNull { s -> word.id in s.wordIds && s.wordIds.all { (rank[it] ?: 0) <= word.rank } }
        }
        return PlacementTest(path, teaching, block = maxNewWordsPerLesson)
    }

    /**
     * Starts the learner [wordsPlaced] words into the path. Those words become known-provisional: heard once,
     * so they come back as reviews soon and mistakes correct themselves. 0 (or skipping the test) starts from zero.
     */
    fun applyPlacement(wordsPlaced: Int, at: Instant) {
        placementAnswers(content.words().sortedBy { it.rank }, wordsPlaced, content.sentences(), at).forEach(store::append)
    }

    fun recordAnswer(sentenceId: SentenceId, answer: Answer, at: Instant) {
        store.append(AnswerRecord(sentenceId, answer, at))
    }

    /**
     * Words the learner knows: understood in at least 3 different sentences on at least 3 different days,
     * with FSRS memory lasting at least 21 days. A known word stops being known after failing twice in a row,
     * until it qualifies again.
     */
    fun knownWords(): Set<WordId> = replay().filterValues { it.known }.keys

    /**
     * How close a Repeat of [sentenceId] was. [transcripts] are the speech recognizer's alternatives as it wrote
     * them; the best one counts, and none at all is Try again. Repeat is practice only: nothing is recorded.
     */
    fun scoreRepeat(sentenceId: SentenceId, transcripts: List<String>): RepeatScore {
        val sentence = requireNotNull(sentencesById[sentenceId]) { "Unknown sentence $sentenceId" }
        return repeatScorer.score(sentence, transcripts)
    }

    /**
     * An exercise of [kind] about [wordId] in [sentenceId]. Wrong options come from words the learner has heard;
     * [random] shuffles options and tiles.
     */
    fun exercise(kind: ExerciseKind, sentenceId: SentenceId, wordId: WordId, random: Random = Random.Default): Exercise {
        val sentence = requireNotNull(sentencesById[sentenceId]) { "Unknown sentence $sentenceId" }
        val word = requireNotNull(wordsById[wordId]) { "Unknown word $wordId" }
        return exerciseMaker.make(kind, sentence, word, replay().keys, random)
    }

    /** The meaning check after hearing [sentenceId]; log its [MeaningCheck.answerFor] with [recordAnswer]. */
    fun meaningCheck(sentenceId: SentenceId, random: Random = Random.Default): MeaningCheck {
        val sentence = requireNotNull(sentencesById[sentenceId]) { "Unknown sentence $sentenceId" }
        return meaningCheckFor(sentence, content.sentences(), random)
    }

    /**
     * How close the learner's turn in a mini dialogue was: [line] is the line they tried to say, scored like
     * Repeat. Practice only: nothing is recorded.
     */
    fun scoreDialogueLine(line: EpisodeLine, transcripts: List<String>): RepeatScore =
        repeatScorer.score(line.asSentence(line.audio), transcripts)

    /** How a Say it attempt went, scored like Repeat. Good and Close count as right. */
    fun scoreSayIt(exercise: Exercise, transcripts: List<String>): RepeatScore =
        repeatScorer.score(exercise.sentence, transcripts)

    fun recordExercise(result: ExerciseResult) {
        store.appendExerciseResult(result)
    }

    /** Grammar notes go before the first sentences that use grammar the learner hasn't read about yet. */
    private fun withNotes(items: List<LessonItem>): List<LessonItem> =
        grammarNotes.assign(items, store.grammarNotesRead().mapTo(mutableSetOf()) { it.point })

    /** The learner read the grammar notes [points]; they won't open a sentence again (they stay a tap away). */
    fun recordGrammarNotes(points: List<GrammarPoint>, at: Instant) {
        val read = store.grammarNotesRead().mapTo(mutableSetOf()) { it.point }
        points.filter { it !in read }.forEach { store.appendGrammarNoteRead(GrammarNoteRead(it, at)) }
    }

    /** The dictionary entry of a tapped token and where the learner stands with it; null for punctuation. */
    fun lookUp(token: Token): WordLookup? {
        val entry = dictionary.entryFor(token) ?: return null
        return WordLookup(entry, token.wordId, token.wordId?.let(::wordStatus))
    }

    /**
     * Like [lookUp] for the token at [index] of a sentence, plus the conjugated word it belongs to (見 in
     * 見ました shows 見ました, from 見る, polite and past).
     */
    fun lookUp(tokens: List<Token>, index: Int): WordLookup? {
        val token = tokens[index]
        val found = lookUp(token) ?: return null
        val readingHere = token.reading.takeIf {
            token.surface == found.entry.headword && it.isNotBlank() && it != found.entry.reading
        }
        val form = conjugations.formAt(tokens, index)
        // The grammar behind the tapped word, so its note can be read again: its endings, or the particle itself.
        val grammar = form?.inflections?.map(GrammarPoint::of)
            ?: listOfNotNull(token.wordId?.let(GrammarPoint::ofWord))
        return found.copy(form = form, readingHere = readingHere, grammar = grammar)
    }

    /**
     * How [word] is said in [sentence] when it is conjugated there (見る heard as 見ました, "vi, miré"), so a
     * lesson can show what was heard rather than the dictionary form; null when it appears in its plain form.
     */
    fun formOf(sentence: Sentence, word: WordId): ConjugatedForm? =
        conjugations.formOfHead(sentence.tokens, sentence.tokens.indexOfFirst { it.wordId == word })

    /** Known by the known-word rule ([knownWords]), heard in an answered sentence, or new. */
    fun wordStatus(id: WordId): WordStatus {
        val memory = replay()[id] ?: return WordStatus.New
        return if (memory.known) WordStatus.Known else WordStatus.Heard
    }

    fun progress(): Progress {
        val memory = replay()
        val known = memory.filterValues { it.known }.keys
        return Progress(
            wordsHeard = memory.size,
            courseWords = content.words().size,
            knownWords = known.size,
            coverage = known.sumOf { shares[it] ?: 0.0 }.coerceAtMost(1.0),
        )
    }

    /** The path through the frequency list, stop by stop, with where the learner is. */
    fun path(): Path = PathLayout.build(content.words(), replay().keys, maxNewWordsPerLesson)

    /**
     * A lesson for any stop on the path, even one far ahead: each of its words in the sentence with the
     * fewest words the learner hasn't heard. Words already heard come back as reviews.
     */
    fun lessonAt(stopIndex: Int, at: Instant): Lesson {
        val memory = replay()
        val stop = path().stops.getOrNull(stopIndex) ?: return Lesson(emptyList())
        val heard = memory.keys.toMutableSet()
        val used = mutableSetOf<SentenceId>()
        val items = mutableListOf<LessonItem>()
        for (word in stop.words) {
            val sentence = content.sentences()
                .filter { it.id !in used && word.id in it.wordIds }
                .minWithOrNull(
                    compareBy<Sentence> { (it.wordIds - heard - word.id).size }
                        .thenBy { memory[word.id]?.timesHeard?.get(it.id) ?: 0 },
                ) ?: continue
            val kind = if (word.id in heard) ItemKind.Review else ItemKind.New
            items += LessonItem(sentence, word, kind)
            used += sentence.id
            heard += word.id
        }
        return Lesson(withNotes(items.sortedBy { if (it.kind == ItemKind.Review) 0 else 1 }))
    }

    /**
     * Each word's share of spoken Japanese. When the bundle has no shares (the hand-made fixture), they are
     * estimated with Zipf's law over a spoken vocabulary of about 20,000 words.
     */
    private val shares: Map<WordId, Double> by lazy {
        val words = content.words()
        if (words.any { it.frequencyShare > 0 }) {
            words.associate { it.id to it.frequencyShare }
        } else {
            val harmonic = (1..ZIPF_VOCABULARY).sumOf { 1.0 / it }
            words.associate { it.id to 1.0 / (it.rank * harmonic) }
        }
    }

    private companion object {
        const val ZIPF_VOCABULARY = 20_000

        /** How many items after a new word its in-lesson check comes. */
        const val CHECK_GAP = 3
    }

    /**
     * Podcast episodes, easiest first, with how much of each the learner can follow. Coverage counts the words
     * the learner has met (heard in an answered sentence, or placed), so an episode opens as soon as nearly all
     * its words have been taught, and listening to it is what turns them into known words.
     */
    fun episodes(): List<EpisodeStatus> {
        val met = replay().keys
        return content.episodes().map { episode ->
            val unmet = episode.wordTokens.distinct().filter { it !in met }.mapNotNull { wordsById[it] }
            EpisodeStatus(episode, episodeCoverage(episode, met), unmet)
        }
    }

    /**
     * Whether a listening check-in is due: the learner has heard at least [CHECK_IN_MIN_WORDS] words, there are
     * enough unseen sentences for one, and the last was [CHECK_IN_EVERY_DAYS] days ago or more.
     */
    fun listeningCheckDue(at: Instant): Boolean {
        val last = store.listeningChecks().maxOfOrNull { it.at }
        if (last != null && Duration.between(last, at).toDays() < CHECK_IN_EVERY_DAYS) return false
        val heard = replay().keys
        return heard.size >= CHECK_IN_MIN_WORDS && unseenSentences(heard).size >= CHECK_IN_SENTENCES
    }

    /**
     * A listening check-in: [CHECK_IN_SENTENCES] sentences the learner has never answered, made only of words
     * they have heard, played near native speed, each with the usual meaning check. It shows real listening
     * growth rather than a feeling of it (Bjork, Dunlosky & Kornell 2013); its answers also count as reviews.
     */
    fun listeningCheck(at: Instant, random: Random = Random.Default): Lesson {
        val memory = replay()
        val chosen = unseenSentences(memory.keys).shuffled(random).take(CHECK_IN_SENTENCES)
        val items = chosen.mapNotNull { sentence ->
            // The item's word is the sentence's weakest one, only so the item has one; the check grades the sentence.
            val word = sentence.wordIds.mapNotNull { wordsById[it] }.minByOrNull { memory[it.id]?.memory?.stability ?: 0.0 }
                ?: return@mapNotNull null
            LessonItem(sentence, word, ItemKind.Review, pace = Pace.STEP_2)
        }
        return Lesson(items, repeats = emptyList(), checkIn = true)
    }

    /**
     * A reading practice session of words the learner has met: kana while a word is young, kanji once it is strong.
     * Meanings are in [language]. Empty until there are enough words to make options from.
     */
    fun readingItems(language: String, count: Int = READING_ITEMS, random: Random = Random.Default): List<ReadingItem> =
        readingPractice.items(replay().mapValues { (_, m) -> m.memory?.stability }, wordsById, language, count, random)

    fun recordListeningCheck(check: ListeningCheck) = store.appendListeningCheck(check)

    fun listeningChecks(): List<ListeningCheck> = store.listeningChecks().sortedBy { it.at }

    private fun unseenSentences(heard: Set<WordId>): List<Sentence> {
        val seen = store.answers().mapTo(mutableSetOf()) { it.sentenceId } + store.exerciseResults().map { it.sentenceId }
        return content.sentences().filter { it.id !in seen && it.wordIds.isNotEmpty() && heard.containsAll(it.wordIds) }
    }

    /** Listening to an episode to the end counts as finishing a lesson for the streak. */
    fun finishEpisode(at: Instant, zone: java.time.ZoneId) = finishLesson(at, zone)

    /** Records a finished lesson on the local date it is in [zone] at [at]; that date never moves afterwards. */
    fun finishLesson(at: Instant, zone: java.time.ZoneId) {
        store.appendFinishedLesson(FinishedLesson(at, at.atZone(zone).toLocalDate()))
    }

    /** The streak, whether today is done, and recent history, for the local date it is in [zone] at [at]. */
    fun today(at: Instant, zone: java.time.ZoneId): Today =
        streakOn(at.atZone(zone).toLocalDate(), store.finishedLessons().mapTo(mutableSetOf()) { it.date })

    /**
     * A sentence to bring [wordId] back in: never one already in this lesson, preferably one not heard yet, and
     * then one in a different voice from the last time the word was heard (talker variability: Barcroft & Sommers 2005).
     */
    private fun reviewSentence(wordId: WordId, heard: Set<WordId>, used: Set<SentenceId>, m: WordState): Sentence? {
        val lastVoice = m.lastSentence?.let { sentencesById[it]?.voice }.orEmpty()
        return content.sentences()
            .filter { it.id !in used && wordId in it.wordIds && heard.containsAll(it.wordIds) }
            .minWithOrNull(compareBy({ m.timesHeard[it.id] ?: 0 }, { lastVoice.isNotEmpty() && it.voice == lastVoice }))
    }

    private fun Sentence.teachesOnly(newWord: WordId, heard: Set<WordId>): Boolean =
        newWord in wordIds && (wordIds - heard) == setOf(newWord)

    /** Rebuilds every word's memory from the answer log and exercise results, in time order. */
    private fun replay(): Map<WordId, WordState> {
        val states = linkedMapOf<WordId, WordState>()
        val events: List<Pair<Instant, Any>> =
            (store.answers().map { it.at to it } + store.exerciseResults().map { it.at to it }).sortedBy { it.first }
        for ((_, event) in events) {
            if (event is ExerciseResult) {
                if (event.wordId !in wordsById || event.sentenceId !in sentencesById) continue
                val day = event.at.atZone(zone).toLocalDate()
                states.getOrPut(event.wordId) { WordState(knownNeedsProduction) }
                    .review(if (event.right) Grade.Good else Grade.Again, event.sentenceId, day, event.at, kind = event.kind)
                continue
            }
            val record = event as AnswerRecord
            val sentence = sentencesById[record.sentenceId] ?: continue
            val words = sentence.wordIds.filter { it in wordsById }
            if (words.isEmpty()) continue
            val failed: Set<WordId> = when (record.answer) {
                Answer.Understood -> emptySet()
                Answer.NotUnderstood -> {
                    // The sentence's focus: its new word, or the words that were due. Failing on a word heard
                    // yesterday doesn't fail every other word around it.
                    val focus = words.filter { states[it]?.isDue(record.at) ?: true }
                    focus.ifEmpty { listOfNotNull(words.minByOrNull { states[it]!!.retrievability(record.at) }) }.toSet()
                }
            }
            val day = record.at.atZone(zone).toLocalDate()
            for (wordId in words) {
                val state = states.getOrPut(wordId) { WordState(knownNeedsProduction) }
                state.review(if (wordId in failed) Grade.Again else Grade.Good, sentence.id, day, record.at)
            }
        }
        return states
    }
}

/** Where and how a word last went wrong: [kind] is the exercise, null for a sentence not understood. */
internal data class Mistake(val sentence: SentenceId, val kind: ExerciseKind?, val at: Instant)

/** How long a mistake stays in the mistakes review; after that, spaced repetition alone brings the word back. */
const val MISTAKE_WINDOW_DAYS = 14L

/** Right answers since a mistake that take a word out of the mistakes review. */
const val MISTAKE_CLEARED_AFTER = 2

/** What the engine remembers about one word while replaying the answer log. */
private class WordState(private val needsProduction: Boolean) {
    var memory: Memory? = null
        private set
    private var lastReview: Instant = Instant.EPOCH
    private val sentencesUnderstood = mutableSetOf<SentenceId>()
    private val daysUnderstood = mutableSetOf<LocalDate>()
    private var failsInARow = 0
    val failedLast: Boolean get() = failsInARow > 0
    private var producedRight = false
    val timesHeard = mutableMapOf<SentenceId, Int>()
    /** The sentence the word was last reviewed in. */
    var lastSentence: SentenceId? = null
        private set
    var known = false
        private set

    /** The last time this word went wrong, if it hasn't been answered right [MISTAKE_CLEARED_AFTER] times since. */
    var mistake: Mistake? = null
        private set
    private var rightSinceMistake = 0

    /** [kind] is the exercise that reviewed the word; null for hearing a sentence and its meaning check. */
    fun review(grade: Grade, sentence: SentenceId, day: LocalDate, at: Instant, kind: ExerciseKind? = null) {
        val produced = kind?.productive == true
        val current = memory
        memory = if (current == null) Fsrs.first(grade) else Fsrs.review(current, grade, daysBetween(lastReview, at))
        lastReview = at
        lastSentence = sentence
        timesHeard[sentence] = (timesHeard[sentence] ?: 0) + 1
        if (grade == Grade.Good) {
            if (mistake != null && ++rightSinceMistake >= MISTAKE_CLEARED_AFTER) mistake = null
            failsInARow = 0
            if (produced) producedRight = true
            sentencesUnderstood += sentence
            daysUnderstood += day
            if (sentencesUnderstood.size >= 3 && daysUnderstood.size >= 3 && Fsrs.intervalDays(memory!!) >= 21 &&
                (producedRight || !needsProduction)
            ) {
                known = true
            }
        } else {
            mistake = Mistake(sentence, kind, at)
            rightSinceMistake = 0
            failsInARow++
            if (failsInARow >= 2) known = false
        }
    }

    fun retrievability(at: Instant): Double = Fsrs.retrievability(memory!!, daysBetween(lastReview, at))

    fun isDue(at: Instant): Boolean = daysBetween(lastReview, at) >= Fsrs.intervalDays(memory!!) - DUE_SLACK_DAYS

    private companion object {
        /** A word due tomorrow morning is already due tonight: lessons happen at different hours each day. */
        const val DUE_SLACK_DAYS = 0.25
    }
}

private fun daysBetween(from: Instant, to: Instant): Double = Duration.between(from, to).toMillis() / 86_400_000.0

/**
 * Steps of the native-speed ladder. Sentences are recorded at about 0.8x natural speed (audio rules in the plan),
 * so 1.25 would be natural speed; the top step stays just under it so sentences never stop being clear (the
 * owner's rule). Adaptation to faster speech: Dupoux & Green 1997; Adank & Janse 2009.
 */
object Pace {
    /** Weakest word's FSRS stability (days) at which each faster step starts. */
    const val STEP_1_DAYS = 7.0
    const val STEP_2_DAYS = 30.0
    const val STEP_1 = 1.1f
    const val STEP_2 = 1.2f

    fun forStability(days: Double): Float = when {
        days >= STEP_2_DAYS -> STEP_2
        days >= STEP_1_DAYS -> STEP_1
        else -> 1f
    }
}

/**
 * Which way lessons lean to keep about 85% of answers right. [thresholdScale] multiplies the memory strength a word
 * needs before each harder exercise.
 */
enum class Tuning(val thresholdScale: Double) {
    /** Under [TUNING_LOW] right: one new word less per lesson, and words stay longer on recognition. */
    Easier(2.0),
    Normal(1.0),

    /** Over [TUNING_HIGH] right: words move to Build it and Say it sooner. New words stay as they are. */
    Harder(0.5),
}

/** The recent answers [LearningEngine.tuning] looks at, and how many it needs before it leans either way. */
const val TUNING_WINDOW = 40
const val TUNING_MIN_ANSWERS = 20
const val TUNING_LOW = 0.80
const val TUNING_HIGH = 0.90

/** New words per lesson never drop below this when lessons lean easier. */
const val MIN_NEW_WORDS_WHEN_EASIER = 2

/** A listening check-in: how often, how long, and how many words the learner needs first. Design choices. */
const val CHECK_IN_EVERY_DAYS = 14L
const val CHECK_IN_SENTENCES = 10
const val CHECK_IN_MIN_WORDS = 60


/** Words in a reading practice session. A design choice: about two minutes. */
const val READING_ITEMS = 10
