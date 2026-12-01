package io.github.danielbolivar.learnjapanese.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import io.github.danielbolivar.learnjapanese.data.ContentBundle

/** Plays sentence audio from the content bundle inside the APK. Main thread only. */
class SentencePlayer(context: Context) {
    private val player = ExoPlayer.Builder(context).build()

    /** Plays at normal speed, or slowed down further (pitch kept) for the Slow button. */
    fun play(audioFile: String, slow: Boolean = false) {
        player.playbackParameters = PlaybackParameters(if (slow) SLOW_SPEED else 1f)
        player.setMediaItem(MediaItem.fromUri("asset:///${ContentBundle.AUDIO_DIR}/$audioFile"))
        player.prepare()
        player.seekTo(0)
        player.play()
    }

    fun stop() = player.stop()

    fun release() = player.release()

    private companion object {
        // The slow file is already word group by word group; on its own it is too close to the
        // normal one for short sentences, so it also plays at this speed.
        const val SLOW_SPEED = 0.75f
    }
}
