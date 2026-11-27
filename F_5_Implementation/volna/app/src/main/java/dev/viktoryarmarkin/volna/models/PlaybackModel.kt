package dev.viktoryarmarkin.volna.models

import android.content.ComponentName
import android.content.Context
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.*
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import dev.viktoryarmarkin.volna.models.services.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** Observable player state lives in Model; Controller only forwards commands. */
class PlaybackModel(private val context: Context) {
    private val mutable = MutableStateFlow(PlaybackState())
    val state = mutable.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var future: ListenableFuture<MediaController>? = null
    private var client: MediaController? = null
    private var ticker: Job? = null
    private var dismissedError: PlaybackException? = null
    private var commandFailed = false
    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish(events.contains(Player.EVENT_TIMELINE_CHANGED) || events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION))
        }
    }
    fun connect() {
        if (future != null) return
        val request = MediaController.Builder(context, SessionToken(context, ComponentName(context, PlaybackService::class.java)))
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (client !== controller) return
                    connectionFailed()
                }
            }).buildAsync()
        future = request
        request.addListener({
            if (future !== request) return@addListener
            try {
                client = request.get().also { it.addListener(listener) }
                publish(true)
                ticker = scope.launch { while (isActive) { publish(); delay(500) } }
            } catch (error: Exception) {
                Log.w("VolnaPlayback", "Could not connect to the player", error)
                connectionFailed()
            }
        }, ContextCompat.getMainExecutor(context))
    }
    fun disconnect() {
        detach()
        mutable.update { it.copy(connected = false, playing = false, buffering = false) }
    }
    private fun connectionFailed() {
        detach()
        mutable.update { it.copy(connected = false, playing = false, buffering = false, problem = Problem.CONNECT) }
    }
    private fun detach() {
        ticker?.cancel()
        ticker = null
        val previousClient = client
        val previousRequest = future
        client = null
        future = null
        dismissedError = null
        previousClient?.removeListener(listener)
        previousRequest?.let(MediaController::releaseFuture)
    }
    private fun publish(queueChanged: Boolean = false) {
        val player = client ?: return
        val error = player.playerError
        if (error == null) dismissedError = null
        mutable.update { old -> old.copy(
            connected = true,
            queue = if (queueChanged) (0 until player.mediaItemCount).map { player.getMediaItemAt(it).track() } else old.queue,
            index = player.currentMediaItemIndex.coerceAtLeast(0),
            playing = player.isPlaying,
            buffering = player.playbackState == Player.STATE_BUFFERING,
            position = player.currentPosition.coerceAtLeast(0),
            duration = player.duration.takeIf { it > 0 && it != C.TIME_UNSET } ?: 0,
            shuffle = player.shuffleModeEnabled, repeat = player.repeatMode,
            hasNext = player.hasNextMediaItem(),
            problem = if (commandFailed || (error != null && error !== dismissedError)) Problem.PLAYBACK else null
        ) }
    }
    private fun command(action: (MediaController) -> Unit) {
        val player = client
        if (player == null) {
            mutable.update { it.copy(problem = Problem.CONNECT) }
            return
        }
        try {
            action(player)
            commandFailed = false
            publish()
        } catch (error: Exception) {
            Log.w("VolnaPlayback", "Playback command failed", error)
            if (client !== player) return
            commandFailed = true
            mutable.update { it.copy(problem = Problem.PLAYBACK) }
        }
    }
    fun play(tracks: List<Track>, index: Int) {
        if (tracks.isEmpty()) return
        command { player ->
            player.setMediaItems(tracks.map { it.mediaItem(context) }, index.coerceIn(0, tracks.lastIndex), 0)
            publish(true)
            player.prepare(); player.play()
        }
    }
    fun toggle() = command {
        if (it.playWhenReady && it.playbackState != Player.STATE_ENDED && it.playerError == null) it.pause()
        else {
            if (it.playbackState == Player.STATE_ENDED) it.seekToDefaultPosition()
            if (it.playbackState == Player.STATE_IDLE || it.playerError != null) it.prepare()
            it.play()
        }
    }
    fun seek(position: Long) = command {
        if (state.value.current?.radio != true && state.value.duration > 0) it.seekTo(position.coerceIn(0, state.value.duration))
    }
    fun next() = command { if (it.hasNextMediaItem()) { it.seekToNextMediaItem(); if (it.playerError != null) it.prepare() } }
    fun previous() = command { if (state.value.current?.radio != true) it.seekToPrevious() }
    fun select(index: Int) = command {
        if (index in 0 until it.mediaItemCount) { it.seekToDefaultPosition(index); it.prepare(); it.play() }
    }
    fun shuffle() = command { if (state.value.current?.radio != true) it.shuffleModeEnabled = !it.shuffleModeEnabled }
    fun repeat() = command {
        if (state.value.current?.radio != true) it.repeatMode = when (it.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
    fun stop() = command { it.stop(); it.clearMediaItems(); publish(true) }
    fun clearError() {
        if (state.value.problem == Problem.CONNECT) return
        commandFailed = false
        // A dismissed engine error must not reappear on every progress poll.
        dismissedError = client?.playerError
        mutable.update { it.copy(problem = null) }
    }
}

