package io.github.danielbolivar.learnjapanese.engine

/** A tiny hand-made content source: words in frequency order and sentences built from them. */
class FixtureContent(
    private val words: List<Word>,
    private val sentences: List<Sentence>,
    private val episodes: List<Episode> = emptyList(),
) : ContentSource {
    override fun words(): List<Word> = words
    override fun sentences(): List<Sentence> = sentences
    override fun episodes(): List<Episode> = episodes
}

fun word(rank: Int, lemma: String, reading: String = lemma) =
    Word(id = WordId(lemma), rank = rank, lemma = lemma, reading = reading, meanings = mapOf("en" to lemma))

/** A sentence whose tokens are the given lemmas; `null` marks a token outside the frequency list. */
fun sentence(id: String, vararg lemmas: String?) = Sentence(
    id = SentenceId(id),
    japanese = lemmas.joinToString("") { it ?: "…" },
    tokens = lemmas.map { Token(surface = it ?: "…", reading = it ?: "…", wordId = it?.let(::WordId)) },
    translations = mapOf("en" to id, "es" to id),
    audio = "$id.opus",
    slowAudio = "$id.slow.opus",
)

/** A sentence built from explicit tokens, for tests that care about surfaces and readings. */
fun sentence(id: String, tokens: List<Token>) = Sentence(
    id = SentenceId(id),
    japanese = tokens.joinToString("") { it.surface },
    tokens = tokens,
    translations = mapOf("en" to id, "es" to id),
    audio = "$id.opus",
    slowAudio = "$id.slow.opus",
)

/** A token of the frequency list (its lemma is its surface); `wordId = null` for punctuation and other non-words. */
fun token(surface: String, reading: String, wordId: String? = surface) =
    Token(surface = surface, reading = reading, wordId = wordId?.let(::WordId))

/** Learner history kept in memory, standing in for the on-device store. */
class InMemoryLearnerStore : LearnerStore {
    private val answers = mutableListOf<AnswerRecord>()
    override fun answers(): List<AnswerRecord> = answers.toList()
    override fun append(record: AnswerRecord) {
        answers += record
    }

    private val finishedLessons = mutableListOf<FinishedLesson>()
    override fun finishedLessons(): List<FinishedLesson> = finishedLessons.toList()
    override fun appendFinishedLesson(record: FinishedLesson) {
        finishedLessons += record
    }

    private val checks = mutableListOf<ListeningCheck>()
    override fun listeningChecks(): List<ListeningCheck> = checks.toList()
    override fun appendListeningCheck(check: ListeningCheck) {
        checks += check
    }

    private val exercises = mutableListOf<ExerciseResult>()
    override fun exerciseResults(): List<ExerciseResult> = exercises.toList()
    override fun appendExerciseResult(result: ExerciseResult) {
        exercises += result
    }

    private val notes = mutableListOf<GrammarNoteRead>()
    override fun grammarNotesRead(): List<GrammarNoteRead> = notes.toList()
    override fun appendGrammarNoteRead(note: GrammarNoteRead) {
        notes += note
    }
}
