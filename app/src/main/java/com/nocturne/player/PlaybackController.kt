package com.nocturne.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nocturne.player.data.AudioTrack
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PlaybackController(
    context: Context,
    private val onConnected: () -> Unit = {}
) {

    private val sessionToken = SessionToken(
        context,
        ComponentName(context, PlaybackService::class.java)
    )

    // Estado que observa la interfaz (canción actual, si suena, etc.).
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    // Canción actual y las que vienen después, en el orden en que sonarán.
    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    // Se avisa de cualquier cambio del reproductor y se actualiza el estado.
    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            publish()

            if (events.containsAny(
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_POSITION_DISCONTINUITY
                )
            ) {
                publishQueue()
            }
        }
    }

    private val controllerFuture: ListenableFuture<MediaController> =
        MediaController.Builder(context, sessionToken)
            .buildAsync()

    init {
        controllerFuture.addListener(
            {
                controller?.addListener(playerListener)

                // Si la música ya estaba sonando, se refleja de inmediato.
                publish()
                publishQueue()

                onConnected()
            },
            { command -> command.run() }
        )
    }

    private val controller: MediaController?
        get() = if (controllerFuture.isDone &&
            !controllerFuture.isCancelled
        ) {
            runCatching { controllerFuture.get() }.getOrNull()
        } else {
            null
        }

    private fun publish() {
        val player = controller ?: return

        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata

        val duration = player.duration.takeIf { it > 0L }
            ?: metadata?.durationMs
            ?: 0L

        _state.value = PlaybackUiState(
            hasMedia = item != null,
            mediaId = item?.mediaId,
            title = metadata?.title?.toString().orEmpty(),
            artist = metadata?.artist?.toString().orEmpty(),
            album = metadata?.albumTitle?.toString().orEmpty(),
            artworkUri = item?.localConfiguration?.uri,
            isPlaying = player.isPlaying,
            durationMs = duration,
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode
        )
    }

    // Recorre la lista en el orden de reproducción (respeta el modo aleatorio).
    private fun publishQueue() {
        val player = controller ?: return
        val timeline = player.currentTimeline

        if (timeline.isEmpty) {
            _queue.value = emptyList()
            return
        }

        val items = ArrayList<QueueItem>()

        var index = player.currentMediaItemIndex
        var guard = 0

        while (index != C.INDEX_UNSET && guard < 1000) {
            val item = player.getMediaItemAt(index)
            val metadata = item.mediaMetadata

            items.add(
                QueueItem(
                    index = index,
                    mediaId = item.mediaId,
                    title = metadata.title?.toString().orEmpty(),
                    artist = metadata.artist?.toString().orEmpty(),
                    uri = item.localConfiguration?.uri,
                    durationMs = metadata.durationMs ?: 0L
                )
            )

            index = timeline.getNextWindowIndex(
                index,
                Player.REPEAT_MODE_OFF,
                player.shuffleModeEnabled
            )

            guard++
        }

        _queue.value = items
    }

    // Salta a una canción de la cola y la reproduce.
    fun playQueueItem(index: Int) {
        val player = controller ?: return

        player.seekTo(index, 0L)
        player.play()
    }

    fun removeQueueItem(index: Int) {
        controller?.removeMediaItem(index)
    }

    // "Reproducir después": coloca la canción justo después de la actual.
    // Con el modo aleatorio no se puede, porque el orden lo decide el reproductor.
    fun moveQueueItemNext(index: Int) {
        val player = controller ?: return

        if (player.shuffleModeEnabled) return

        val current = player.currentMediaItemIndex
        val target = if (index > current) current + 1 else current

        if (index != target) {
            player.moveMediaItem(index, target)
        }
    }

    fun currentPosition(): Long =
        (controller?.currentPosition ?: 0L).coerceAtLeast(0L)

    fun playTracks(
        tracks: List<AudioTrack>,
        startIndex: Int = 0,
        shuffle: Boolean = false
    ) {
        val player = controller ?: return
        if (tracks.isEmpty()) return

        val mediaItems = tracks.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(track.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setDurationMs(track.duration)
                        .build()
                )
                .build()
        }

        player.setMediaItems(mediaItems, startIndex, 0L)
        player.shuffleModeEnabled = shuffle
        player.prepare()
        player.play()
    }

    fun play() {
        controller?.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun togglePlayPause() {
        val player = controller ?: return

        if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    fun next() {
        controller?.seekToNextMediaItem()
    }

    fun previous() {
        // Si la canción lleva más de unos segundos, vuelve a su inicio;
        // si no, pasa a la anterior.
        controller?.seekToPrevious()
    }

    // Pasa siempre a la canción anterior (al deslizar la portada).
    fun previousItem() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
    }

    fun toggleShuffle() {
        val player = controller ?: return
        player.shuffleModeEnabled = !player.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val player = controller ?: return

        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun release() {
        controller?.removeListener(playerListener)
        MediaController.releaseFuture(controllerFuture)
    }
}