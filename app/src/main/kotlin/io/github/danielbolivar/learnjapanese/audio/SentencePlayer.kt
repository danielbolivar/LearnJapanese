package io.github.danielbolivar.learnjapanese.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import io.github.danielbolivar.learnjapanese.LearnJapaneseApp

/** Plays sentence and word audio, from the APK or a downloaded audio pack. Main thread only. */
class SentencePlayer(context: Context) {
    private val player = ExoPlayer.Builder(context).build()
    private val packs = (context.applicationContext as LearnJapaneseApp).audioPacks

    /**
     * Plays at [pace] (1 as recorded; faster for sentences of strong words), or slowed down further for the Slow
     * button. Pitch is kept either way.
     */
    fun play(audioFile: String, slow: Boolean = false, pace: Float = 1f) {
        // Not downloaded yet: stay silent rather than fail; Home shows the download.
        val uri = packs.uri(audioFile) ?: return player.stop()
        player.playbackParameters = PlaybackParameters(if (slow) SLOW_SPEED else pace)
        player.setMediaItem(MediaItem.fromUri(uri))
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
