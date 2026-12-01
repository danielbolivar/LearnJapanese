package io.github.danielbolivar.learnjapanese.engine

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** How a word went in a reviewed sentence. The learner never sees these: "Understood" is good, "Didn't understand" is again. */
internal enum class Grade(val value: Int) { Again(1), Good(3) }

/** FSRS memory of one word: how long it lasts ([stability], in days) and how hard it is ([difficulty], 1 to 10). */
internal data class Memory(val stability: Double, val difficulty: Double)

/**
 * The FSRS-5 scheduler with its published default weights, aiming at 90% recall.
 * See https://github.com/open-spaced-repetition/fsrs4anki/wiki/The-Algorithm.
 */
internal object Fsrs {
    private val w = doubleArrayOf(
        0.40255, 1.18385, 3.173, 15.69105, 7.1949, 0.5345, 1.4604, 0.0046, 1.54575, 0.1192,
        1.01925, 1.9395, 0.11, 0.29605, 2.2698, 0.2315, 2.9898, 0.51655, 0.6621,
    )
    private const val DECAY = -0.5
    private const val FACTOR = 19.0 / 81.0

    fun first(grade: Grade): Memory = Memory(stability = w[grade.value - 1], difficulty = initialDifficulty(grade.value))

    /** Chance of recalling the word [elapsedDays] after the last review. */
    fun retrievability(memory: Memory, elapsedDays: Double): Double =
        (1 + FACTOR * max(0.0, elapsedDays) / memory.stability).pow(DECAY)

    /** Days until recall drops to 90%: when the word is due again. Never less than one day. */
    fun intervalDays(memory: Memory): Int = max(1, memory.stability.roundToInt())

    fun review(memory: Memory, grade: Grade, elapsedDays: Double): Memory {
        val g = grade.value
        val stability = if (elapsedDays < 1.0) {
            // Same-day review: a short-term nudge instead of a full review.
            memory.stability * exp(w[17] * (g - 3 + w[18]))
        } else {
            val r = retrievability(memory, elapsedDays)
            when (grade) {
                Grade.Good -> memory.stability *
                    (exp(w[8]) * (11 - memory.difficulty) * memory.stability.pow(-w[9]) * (exp(w[10] * (1 - r)) - 1) + 1)
                Grade.Again -> min(
                    memory.stability,
                    w[11] * memory.difficulty.pow(-w[12]) * ((memory.stability + 1).pow(w[13]) - 1) * exp(w[14] * (1 - r)),
                )
            }
        }
        return Memory(stability = max(0.01, stability), difficulty = nextDifficulty(memory.difficulty, g))
    }

    private fun initialDifficulty(g: Int): Double = clampDifficulty(w[4] - exp(w[5] * (g - 1)) + 1)

    private fun nextDifficulty(d: Double, g: Int): Double {
        val damped = d + (-w[6] * (g - 3)) * (10 - d) / 9
        // Mean reversion towards the difficulty of an "easy" first answer, so difficulty never gets stuck.
        return clampDifficulty(w[7] * (w[4] - exp(w[5] * 3) + 1) + (1 - w[7]) * damped)
    }

    private fun clampDifficulty(d: Double) = d.coerceIn(1.0, 10.0)
}
