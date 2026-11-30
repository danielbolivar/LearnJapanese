package io.github.danielbolivar.learnjapanese.audio

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import io.github.danielbolivar.learnjapanese.data.ContentBundle

/** Plays sentence audio from the content bundle inside the APK. Main thread only. */
class SentencePlayer(context: Context) {
    private val player = ExoPlayer.Builder(context).build()

    fun play(audioFile: String) {
        player.setMediaItem(MediaItem.fromUri("asset:///${ContentBundle.AUDIO_DIR}/$audioFile"))
        player.prepare()
        player.seekTo(0)
        player.play()
    }

    fun stop() = player.stop()

    fun release() = player.release()
}
