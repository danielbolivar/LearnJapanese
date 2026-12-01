package io.github.danielbolivar.learnjapanese.engine

/**
 * One stop on the path: a lesson's worth of words, in frequency order. [heard] of its words have been
 * heard already. Every stop can be started; nothing is locked.
 */
data class PathStop(
    val index: Int,
    val words: List<Word>,
    val heard: Int,
) {
    val done: Boolean get() = heard == words.size
}

/** A block of the frequency list (words [firstRank] to [lastRank]), split into stops. */
data class PathBlock(
    val firstRank: Int,
    val lastRank: Int,
    val stops: List<PathStop>,
)

/** The whole path, and the stop the learner is at: the first one with a word still unheard (null when all are heard). */
data class Path(val blocks: List<PathBlock>, val current: Int?) {
    val stops: List<PathStop> get() = blocks.flatMap { it.stops }
}

internal object PathLayout {
    /** Block sizes along the frequency list: the first 100 words, then the next 200, and so on. */
    private val BLOCK_SIZES = listOf(100, 200, 200, 500, 1000)
    private const val LATER_BLOCK_SIZE = 1000

    fun build(words: List<Word>, heard: Set<WordId>, wordsPerStop: Int): Path {
        val byRank = words.sortedBy { it.rank }
        val blocks = mutableListOf<PathBlock>()
        var start = 0
        var stopIndex = 0
        var blockNumber = 0
        while (start < byRank.size) {
            val size = BLOCK_SIZES.getOrElse(blockNumber) { LATER_BLOCK_SIZE }
            val blockWords = byRank.subList(start, minOf(start + size, byRank.size))
            val stops = blockWords.chunked(wordsPerStop).map { chunk ->
                PathStop(index = stopIndex++, words = chunk, heard = chunk.count { it.id in heard })
            }
            blocks += PathBlock(firstRank = start + 1, lastRank = start + blockWords.size, stops = stops)
            start += size
            blockNumber++
        }
        val current = blocks.asSequence().flatMap { it.stops }.firstOrNull { !it.done }?.index
        return Path(blocks, current)
    }
}
