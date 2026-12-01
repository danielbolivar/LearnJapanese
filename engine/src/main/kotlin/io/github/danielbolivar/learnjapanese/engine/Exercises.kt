package io.github.danielbolivar.learnjapanese.engine

import java.time.Instant
import kotlin.random.Random

/**
 * The kinds of exercise, from easiest to hardest (the strength ladder in
 * docs/research/practice-and-repetition.md). Each practices one target word inside a sentence.
 */
enum class ExerciseKind {
    /** Hear the sentence, pick what the target word means. */
    MeaningPick,

    /** Hear the sentence, see it with the target word blanked, pick the missing word. */
    FillGap,

    /** See the sentence's meaning, build the Japanese sentence from word tiles. */
    BuildIt,

    /** See the sentence's meaning, say the Japanese sentence out loud. */
    SayIt,
    ;

    /** The learner produces Japanese from its meaning, rather than recognizing it. */
    val productive: Boolean get() = this == BuildIt || this == SayIt
}

/**
 * One exercise about [target] in [sentence].
 *
 * - [ExerciseKind.MeaningPick]: [options] are 4 words, one of them [target]; the learner picks by meaning.
 * - [ExerciseKind.FillGap]: [options] are 4 words, one of them [target]; [gap] is the target's token index.
 * - [ExerciseKind.BuildIt]: [tiles] are the sentence's tokens (no punctuation) plus distractors, shuffled;
 *   [answer] is the right order.
 * - [ExerciseKind.SayIt]: no options; the attempt is scored like Repeat.
 */
data class Exercise(
    val kind: ExerciseKind,
    val sentence: Sentence,
    val target: Word,
    val options: List<Word> = emptyList(),
    val gap: Int = -1,
    val tiles: List<String> = emptyList(),
    val answer: List<String> = emptyList(),
) {
    /** Whether [picked] is the right option of a Meaning pick or Fill the gap. */
    fun isRight(picked: Word): Boolean = picked.id == target.id

    /** Whether [built] (tile surfaces in the learner's order) is the sentence of a Build it. */
    fun isRight(built: List<String>): Boolean = built == answer
}

/** The result of one exercise, logged next to the answers. [right] grades the target word only. */
data class ExerciseResult(
    val kind: ExerciseKind,
    val sentenceId: SentenceId,
    val wordId: WordId,
    val right: Boolean,
    val at: Instant,
)

/** How many options a Meaning pick or Fill the gap has, the right one included. */
const val EXERCISE_OPTIONS = 4

/** How many wrong tiles a Build it adds to the sentence's own. */
const val BUILD_IT_DISTRACTORS = 2

/**
 * Makes exercises over the content, with plausible wrong options (see [distractors]). Option and tile order is
 * shuffled with [random].
 */
internal class ExerciseMaker(private val content: ContentSource) {
    private val words by lazy { content.words().sortedBy { it.rank } }

    fun make(kind: ExerciseKind, sentence: Sentence, target: Word, heard: Set<WordId>, random: Random): Exercise {
        require(target.id in sentence.wordIds) { "${target.lemma} is not in ${sentence.id.value}" }
        return when (kind) {
            ExerciseKind.MeaningPick -> Exercise(kind, sentence, target, options = options(target, heard, random))
            ExerciseKind.FillGap -> Exercise(
                kind, sentence, target,
                options = options(target, heard, random),
                gap = sentence.tokens.indexOfFirst { it.wordId == target.id },
            )
            ExerciseKind.BuildIt -> {
                val answer = sentence.tokens.filterNot { it.isPunctuation() }.map { it.surface }
                val extra = distractors(target, heard, BUILD_IT_DISTRACTORS, exclude = answer.toSet()).map { it.lemma }
                Exercise(kind, sentence, target, tiles = (answer + extra).shuffled(random), answer = answer)
            }
            ExerciseKind.SayIt -> Exercise(kind, sentence, target)
        }
    }

    private fun options(target: Word, heard: Set<WordId>, random: Random): List<Word> =
        (distractors(target, heard, EXERCISE_OPTIONS - 1, exclude = emptySet()) + target).shuffled(random)

    /**
     * Plausible wrong answers, so an exercise is never solved by elimination: the same word class as [target]
     * first (a verb among verbs), then words the learner has heard, then a similar length when said, then the
     * closest in frequency rank. Never one with the target's meaning or reading.
     */
    private fun distractors(target: Word, heard: Set<WordId>, count: Int, exclude: Set<String>): List<Word> {
        val targetLength = target.reading.length
        return words
            .filter { it.id != target.id && it.reading != target.reading && it.lemma !in exclude && !sameMeaning(it, target) }
            .sortedWith(
                compareBy<Word> { if (it.wordClass == target.wordClass) 0 else 1 }
                    .thenBy { if (it.id in heard) 0 else 1 }
                    .thenBy { if (kotlin.math.abs(it.reading.length - targetLength) <= 1) 0 else 1 }
                    .thenBy { kotlin.math.abs(it.rank - target.rank) }
                    .thenBy { it.rank },
            )
            .take(count)
    }

    private fun sameMeaning(a: Word, b: Word): Boolean =
        a.meanings.any { (lang, meaning) -> b.meanings[lang]?.equals(meaning, ignoreCase = true) == true }
}

/** Punctuation and symbols: not a tile, not a word. */
internal fun Token.isPunctuation(): Boolean =
    wordId == null && surface.isNotEmpty() && surface.all { !Character.isLetterOrDigit(it) }

/**
 * The meaning check after hearing a sentence: [options] are [MEANING_CHECK_OPTIONS] sentences, [sentence] among
 * them; the learner picks the one whose translation is what they heard. Right means Understood.
 */
data class MeaningCheck(val sentence: Sentence, val options: List<Sentence>) {
    fun answerFor(picked: Sentence): Answer = if (picked.id == sentence.id) Answer.Understood else Answer.NotUnderstood
}

/** How many translations a meaning check offers, the right one included. */
const val MEANING_CHECK_OPTIONS = 3

/**
 * Wrong translations for a meaning check that are easy to confuse with the right one: sentences sharing the most
 * words with it (so they sound alike and mean something close), then the closest in length; never with the same
 * translation. Shuffled among the nearest few so the check never repeats itself exactly.
 */
internal fun meaningCheckFor(sentence: Sentence, all: List<Sentence>, random: Random): MeaningCheck {
    val length = sentence.tokens.size
    val words = sentence.wordIds
    val others = all.filter { it.id != sentence.id && it.translations.none { (lang, t) -> sentence.translations[lang] == t } }
        .sortedWith(
            compareByDescending<Sentence> { (it.wordIds intersect words).size }
                .thenBy { kotlin.math.abs(it.tokens.size - length) }
                .thenBy { it.id.value },
        )
    val related = others.filter { (it.wordIds intersect words).isNotEmpty() }.take(MEANING_CHECK_OPTIONS + 2)
    val pool = (if (related.size >= MEANING_CHECK_OPTIONS - 1) related else others.take(MEANING_CHECK_OPTIONS + 1)).shuffled(random)
    return MeaningCheck(sentence, (pool.take(MEANING_CHECK_OPTIONS - 1) + sentence).shuffled(random))
}
