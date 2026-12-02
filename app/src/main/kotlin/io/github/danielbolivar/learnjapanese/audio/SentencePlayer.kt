package io.github.danielbolivar.learnjapanese.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.github.danielbolivar.learnjapanese.LearnJapaneseApp

/** Plays sentence and word audio, from the APK or a downloaded audio pack. Main thread only. */
class SentencePlayer(context: Context) {
    private val player = ExoPlayer.Builder(context).build()
    private val packs = (context.applicationContext as LearnJapaneseApp).audioPacks
    private var onDone: (() -> Unit)? = null

    init {
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) onDone?.also { onDone = null }?.invoke()
            }
        })
    }

    /**
     * Plays at [pace] (1 as recorded; faster for sentences of strong words), or slowed down further for the Slow
     * button. Pitch is kept either way.
     */
    fun play(audioFile: String, slow: Boolean = false, pace: Float = 1f, onDone: (() -> Unit)? = null) {
        this.onDone = null
        // Not downloaded yet: stay silent rather than fail; Home shows the download.
        val uri = packs.uri(audioFile) ?: return player.stop().also { onDone?.invoke() }
        this.onDone = onDone
        player.playbackParameters = PlaybackParameters(if (slow) SLOW_SPEED else pace)
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.seekTo(0)
        player.play()
    }

    /** Stops playing; a pending [play] onDone is dropped. */
    fun stop() {
        onDone = null
        player.stop()
    }

    fun release() = player.release()

    private companion object {
        // The slow file is already word group by word group; on its own it is too close to the
        // normal one for short sentences, so it also plays at this speed.
        const val SLOW_SPEED = 0.75f
    }
}
