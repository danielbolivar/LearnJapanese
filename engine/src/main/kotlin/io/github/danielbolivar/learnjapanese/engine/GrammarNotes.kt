package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant

/**
 * One piece of grammar a short note explains: how Japanese sentences are put together, a particle, the copula
 * or a verb ending. The app holds the words of each note; the engine decides when each one is shown.
 * Entries are in teaching priority: when a sentence brings more than fits, the earlier ones go first.
 */
enum class GrammarPoint(
    /** The verb ending this note explains, if it is one. */
    val inflection: Inflection? = null,
) {
    /** The verb goes last; particles come after the word they mark; endings stick to the verb. */
    WordOrder,

    /** です / だ after a noun: "is". */
    Copula,

    /** は */
    TopicParticle,

    /** が */
    SubjectParticle,

    /** を */
    ObjectParticle,

    /** に */
    TargetParticle,

    /** で */
    PlaceParticle,

    /** の */
    PossessiveParticle,

    /** も */
    AlsoParticle,

    /** と */
    AndParticle,

    /** か at the end: a question. */
    QuestionParticle,

    /** から / まで */
    FromUntilParticles,

    /** へ */
    DirectionParticle,

    /** ね / よ at the end. */
    SentenceEndParticles,

    Polite(Inflection.Polite),
    Past(Inflection.Past),
    Negative(Inflection.Negative),
    TeForm(Inflection.TeForm),
    Want(Inflection.Want),
    Ongoing(Inflection.Ongoing),
    Request(Inflection.Request),
    Conditional(Inflection.Conditional),
    Try(Inflection.Try),
    Favor(Inflection.Favor),
    Completion(Inflection.Completion),
    InAdvance(Inflection.InAdvance),
    LeftDone(Inflection.LeftDone),
    TowardHere(Inflection.TowardHere),
    OnwardFromHere(Inflection.OnwardFromHere),
    While(Inflection.While),
    Listing(Inflection.Listing),
    PassiveOrPotential(Inflection.PassiveOrPotential),
    Causative(Inflection.Causative),
    Hearsay(Inflection.Hearsay),
    Should(Inflection.Should),
    Respectful(Inflection.Respectful),
    ;

    companion object {
        /** The note that explains a verb ending. */
        fun of(inflection: Inflection): GrammarPoint = entries.first { it.inflection == inflection }

        /** The note that explains a particle or the copula, by its word id; null for other words. */
        fun ofWord(id: WordId): GrammarPoint? = BY_WORD[id.value]

        private val BY_WORD = mapOf(
            "です" to Copula,
            "だ" to Copula,
            "は" to TopicParticle,
            "が" to SubjectParticle,
            "を" to ObjectParticle,
            "に" to TargetParticle,
            "で" to PlaceParticle,
            "の" to PossessiveParticle,
            "も" to AlsoParticle,
            "と" to AndParticle,
            "か" to QuestionParticle,
            "から" to FromUntilParticles,
            "まで" to FromUntilParticles,
            "へ" to DirectionParticle,
            "ね" to SentenceEndParticles,
            "よ" to SentenceEndParticles,
        )
    }
}

/** A grammar note the learner has read, and when. Once read, it is not shown before a sentence again. */
data class GrammarNoteRead(val point: GrammarPoint, val at: Instant)

/**
 * Finds the grammar a sentence uses and picks which notes come before which sentences of a lesson: each note
 * once, before the first sentence that needs it, a few at a time (see docs/research/grammar-notes.md).
 */
internal class GrammarNotes(private val conjugations: Conjugations) {
    /** The grammar points [sentence] uses, in teaching priority. */
    fun pointsIn(sentence: Sentence): List<GrammarPoint> {
        val forms = conjugations.formsIn(sentence.tokens)
        val inForms = forms.flatMapTo(mutableSetOf()) { (span, _) -> span }
        val found = mutableSetOf<GrammarPoint>()
        forms.forEach { (_, inflections) -> inflections.forEach { found += GrammarPoint.of(it) } }
        sentence.tokens.forEachIndexed { i, token ->
            val point = token.wordId?.let(GrammarPoint::ofWord) ?: return@forEachIndexed
            // です after a verb or adjective is its polite ending, already counted with the form.
            if (point == GrammarPoint.Copula && i in inForms) return@forEachIndexed
            found += point
        }
        // How a sentence is put together comes first, with the first sentence that has any grammar at all.
        if (found.isNotEmpty()) found += GrammarPoint.WordOrder
        return found.sortedBy { it.ordinal }
    }

    /**
     * [items] with their notes: a sentence gets the points it uses that are not [read] yet and not explained earlier
     * in the lesson, at most [POINTS_PER_SENTENCE] per sentence and [NOTES_PER_LESSON] sentences with notes per
     * lesson. Points left over come with a later sentence that uses them.
     */
    fun assign(items: List<LessonItem>, read: Set<GrammarPoint>): List<LessonItem> {
        val explained = read.toMutableSet()
        var notes = 0
        return items.map { item ->
            if (notes >= NOTES_PER_LESSON) return@map item
            val points = pointsIn(item.sentence).filter { it !in explained }.take(POINTS_PER_SENTENCE)
            if (points.isEmpty()) return@map item
            explained += points
            notes++
            item.copy(notes = points)
        }
    }

    companion object {
        /** Grammar points explained before one sentence: a short card, not a lecture. */
        const val POINTS_PER_SENTENCE = 2

        /** Sentences per lesson that open with a note. */
        const val NOTES_PER_LESSON = 3
    }
}
