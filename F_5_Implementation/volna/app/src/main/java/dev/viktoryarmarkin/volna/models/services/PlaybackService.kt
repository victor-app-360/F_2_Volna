package dev.viktoryarmarkin.volna.models.services

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dev.viktoryarmarkin.volna.MainActivity
import dev.viktoryarmarkin.volna.VolnaApplication
import dev.viktoryarmarkin.volna.models.ListeningTracker
import kotlinx.coroutines.*

/** The Model owns sound in a service, independently of any Compose screen. */
@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private lateinit var player: ExoPlayer
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val library get() = (application as VolnaApplication).library
    private val store get() = library.store
    private val listening = ListeningTracker { library.recordPlay(it) }
    private var lastCheckpoint: AppStore.Checkpoint? = null

    override fun onCreate() {
        super.onCreate()
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
            .setHandleAudioBecomingNoisy(true).setWakeMode(C.WAKE_MODE_LOCAL).build()
        val saved = store.checkpoint()
        player.repeatMode = saved.repeat
        player.shuffleModeEnabled = saved.shuffle
        if (saved.tracks.isNotEmpty()) {
            player.setMediaItems(saved.tracks.map { it.mediaItem(this) }, saved.index,
                if (saved.tracks[saved.index].radio) 0 else saved.position)
            // Restore the queue without fetching streams or starting playback.
        }
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(item: MediaItem?, reason: Int) { listening.reset(); save() }
            override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) { listening.seek() }
            override fun onIsPlayingChanged(isPlaying: Boolean) { sample(); save() }
            override fun onPlaybackStateChanged(playbackState: Int) { save() }
        })
        val intent = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        session = MediaSession.Builder(this, player).setSessionActivity(intent).build()
        scope.launch {
            var ticks = 0
            while (isActive) {
                sample()
                if (++ticks % 10 == 0) save()
                delay(500)
            }
        }
    }
    private fun sample() {
        val track = player.currentMediaItem?.track()
        listening.sample(track?.id, player.currentPosition.coerceAtLeast(0),
            player.duration.takeIf { it > 0 } ?: 0, player.isPlaying, track?.radio == true)
    }
    private fun save() {
        val tracks = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).track() }
        val snapshot = AppStore.Checkpoint(tracks, player.currentMediaItemIndex.coerceAtLeast(0),
            // A completed track must restore at its beginning, not beyond EOF.
            if (tracks.getOrNull(player.currentMediaItemIndex)?.radio == true || player.playbackState == Player.STATE_ENDED) 0 else player.currentPosition.coerceAtLeast(0),
            player.repeatMode, player.shuffleModeEnabled)
        if (snapshot != lastCheckpoint) {
            val queueChanged = tracks != lastCheckpoint?.tracks
            store.checkpoint(snapshot)
            lastCheckpoint = snapshot
            if (queueChanged) library.releaseUnusedFolderAccess(tracks)
        }
    }
    // Expose media controls only to this app and user/system-trusted controllers.
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        if (controllerInfo.uid == android.os.Process.myUid() || controllerInfo.isTrusted) session else null
    override fun onTaskRemoved(rootIntent: Intent?) {
        save()
        if (!player.playWhenReady || player.mediaItemCount == 0 || player.playbackState == Player.STATE_ENDED) stopSelf()
    }
    override fun onDestroy() {
        save()
        scope.cancel()
        session?.release()
        player.release()
        super.onDestroy()
    }
}

