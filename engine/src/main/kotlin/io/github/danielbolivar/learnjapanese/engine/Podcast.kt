package io.github.danielbolivar.learnjapanese.engine

@JvmInline
value class EpisodeId(val value: String)

/** One line of an episode: who says it (A, B or N for the narrator), its words and its own audio clip. */
data class EpisodeLine(
    val speaker: String,
    val japanese: String,
    val tokens: List<Token>,
    /** Translation per app language code ("es", "en"). */
    val translations: Map<String, String>,
    /** Audio file name inside the content bundle. */
    val audio: String,
)

/** A podcast episode: a short story or dialogue of a few minutes, played line after line. */
data class Episode(
    val id: EpisodeId,
    /** Title per app language code ("es", "en"). */
    val titles: Map<String, String>,
    val lines: List<EpisodeLine>,
) {
    /** Every token that is a course word, counted as often as it is said. */
    val wordTokens: List<WordId> get() = lines.flatMap { line -> line.tokens.mapNotNull { it.wordId } }
}

/** An episode and where the learner stands with it. */
data class EpisodeStatus(
    val episode: Episode,
    /** Share of the episode's word tokens the learner has met (0 to 1). */
    val coverage: Double,
) {
    val unlocked: Boolean get() = coverage >= UNLOCK_COVERAGE

    companion object {
        /** An episode opens once the learner has met the words of about 95% of what it says. */
        const val UNLOCK_COVERAGE = 0.95
    }
}

/** Share of [episode]'s word tokens that are in [met]; an episode with no words is fully covered. */
internal fun episodeCoverage(episode: Episode, met: Set<WordId>): Double {
    val tokens = episode.wordTokens
    if (tokens.isEmpty()) return 1.0
    return tokens.count { it in met }.toDouble() / tokens.size
}
