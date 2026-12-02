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
    /** Listening questions: shown before the episode plays, answered after it. Empty in older bundles. */
    val questions: List<EpisodeQuestion> = emptyList(),
    /**
     * A mini dialogue: the app says the A lines and the learner says the B lines out loud. It opens like an
     * episode, at 95% of its words met.
     */
    val dialogue: Boolean = false,
) {
    /** Every token that is a course word, counted as often as it is said. */
    val wordTokens: List<WordId> get() = lines.flatMap { line -> line.tokens.mapNotNull { it.wordId } }

    companion object {
        /** In a mini dialogue, the learner's part. */
        const val LEARNER = "B"
    }
}

/** A line as a sentence, so it can be scored like Repeat. */
internal fun EpisodeLine.asSentence(id: String) =
    Sentence(SentenceId(id), japanese, tokens, translations, audio = audio, slowAudio = "")

/**
 * A question to listen for (Vandergrift & Tafaghodtari 2010; prequestions: Pan & Carpenter 2023). Texts are per app
 * language code; [options] come right answer first, so show them shuffled.
 */
data class EpisodeQuestion(
    val question: Map<String, String>,
    val options: List<Map<String, String>>,
) {
    val right: Map<String, String> get() = options.first()
}

/** An episode and where the learner stands with it. */
data class EpisodeStatus(
    val episode: Episode,
    /** Share of the episode's word tokens the learner has met (0 to 1). */
    val coverage: Double,
    /** Course words in the episode the learner hasn't met yet, in order of first appearance: worth a look first. */
    val newWords: List<Word> = emptyList(),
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
