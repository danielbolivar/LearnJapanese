package io.github.danielbolivar.learnjapanese.podcast

import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import io.github.danielbolivar.learnjapanese.MainActivity
import io.github.danielbolivar.learnjapanese.LearnJapaneseApp
import io.github.danielbolivar.learnjapanese.audio.AudioPacks
import io.github.danielbolivar.learnjapanese.data.ContentBundle

/**
 * Plays podcast episodes in the background: playback goes on with the screen off, and Media3 shows the
 * controls in the notification and on the lock screen. The app talks to it through [PodcastPlayer].
 */
class PodcastService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
                /* handleAudioFocus = */ true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(open)
            .setCallback(LineAudio((application as LearnJapaneseApp).audioPacks))
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /** Swiping the app away stops playback only if nothing is playing. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    /** A line's media id is its audio file in the bundle; the session turns it back into a playable URI. */
    private class LineAudio(private val packs: AudioPacks) : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = Futures.immediateFuture(
            mediaItems.mapTo(mutableListOf()) { item ->
                // A line whose pack is still downloading keeps its bundle path and is skipped as unplayable.
                // Hands-free review adds files made on the phone (its pause and spoken meanings): `file:` ids.
                val uri = if (item.mediaId.startsWith("file:")) {
                    Uri.fromFile(java.io.File(item.mediaId.removePrefix("file:")))
                } else {
                    packs.uri(item.mediaId) ?: Uri.parse("asset:///${ContentBundle.AUDIO_DIR}/${item.mediaId}")
                }
                item.buildUpon().setUri(uri).build()
            },
        )
    }
}
