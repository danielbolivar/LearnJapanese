package io.github.danielbolivar.learnjapanese.podcast

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.danielbolivar.learnjapanese.engine.Episode
import io.github.danielbolivar.learnjapanese.engine.EpisodeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the podcast player is doing: which episode, which line, and whether it is playing. */
data class PodcastState(
    val episode: EpisodeId? = null,
    val line: Int = 0,
    val playing: Boolean = false,
)

/**
 * The app's handle on [PodcastService]: an episode becomes a playlist, one item per line, so the transcript
 * can follow along and a tap on a line jumps to it. Main thread only.
 */
class PodcastPlayer(context: Context) {
    private val _state = MutableStateFlow(PodcastState())
    val state: StateFlow<PodcastState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private val waiting = mutableListOf<(MediaController) -> Unit>()
    private var episode: EpisodeId? = null
    private var onFinished: () -> Unit = {}

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(player)
            if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) && player.playbackState == Player.STATE_ENDED) {
                onFinished()
            }
        }
    }

    init {
        val token = SessionToken(context, ComponentName(context, PodcastService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val c = future.get()
            controller = c
            c.addListener(listener)
            waiting.forEach { it(c) }
            waiting.clear()
            publish(c)
        }, ContextCompat.getMainExecutor(context))
    }

    private fun withController(action: (MediaController) -> Unit) {
        controller?.let(action) ?: waiting.add(action)
    }

    private fun publish(player: Player) {
        _state.value = PodcastState(episode, player.currentMediaItemIndex.coerceAtLeast(0), player.isPlaying)
    }

    /**
     * Loads [episode] (titled [title] in the notification) unless it is already loaded, and starts it.
     * [onFinished] runs when it plays to the end.
     */
    fun play(episode: Episode, title: String, onFinished: () -> Unit) {
        this.onFinished = onFinished
        withController { c ->
            if (this.episode != episode.id || c.mediaItemCount != episode.lines.size) {
                this.episode = episode.id
                c.setMediaItems(
                    episode.lines.map { line ->
                        MediaItem.Builder()
                            .setMediaId(line.audio)
                            .setMediaMetadata(
                                MediaMetadata.Builder().setTitle(title).setArtist(line.japanese).setAlbumTitle("LearnJapanese").build(),
                            )
                            .build()
                    },
                )
                c.prepare()
            } else if (c.playbackState == Player.STATE_ENDED) {
                c.seekTo(0, 0)
            }
            c.play()
        }
    }

    fun toggle() = withController { if (it.isPlaying) it.pause() else it.play() }

    fun pause() = withController { it.pause() }

    fun seekToLine(index: Int) = withController {
        it.seekTo(index, 0)
        it.play()
    }

    fun previous() = withController { seekToLineOf(it, it.currentMediaItemIndex - 1) }

    fun next() = withController { seekToLineOf(it, it.currentMediaItemIndex + 1) }

    private fun seekToLineOf(c: MediaController, index: Int) {
        if (index in 0 until c.mediaItemCount) c.seekTo(index, 0)
    }

    /** Disconnects; the service keeps playing in the background if an episode is on. */
    fun release() {
        controller?.removeListener(listener)
        controller?.release()
        controller = null
    }
}
