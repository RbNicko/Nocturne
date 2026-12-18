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

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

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

    fun playQueueItem(index: Int) {
        val player = controller ?: return

        player.seekTo(index, 0L)
        player.play()
    }

    fun removeQueueItem(index: Int) {
        controller?.removeMediaItem(index)
    }

    fun moveQueueItemNext(index: Int) {
        val player = controller ?: return

        if (player.shuffleModeEnabled) return

        val current = player.currentMediaItemIndex
        val target = if (index > current) current + 1 else current

        if (index != target) {
            player.moveMediaItem(index, target)
        }
    }

    fun moveQueueItem(index: Int, targetIndex: Int) {
        val player = controller ?: return

        if (player.shuffleModeEnabled) return

        val current = player.currentMediaItemIndex
        val last = player.mediaItemCount - 1

        if (current < 0 || last <= current) return
        if (index <= current || index > last) return

        val target = targetIndex.coerceIn(current + 1, last)

        if (index != target) {
            player.moveMediaItem(index, target)
        }
    }

    fun hasMedia(): Boolean {
        val player = controller ?: return false
        return player.currentMediaItem != null || player.mediaItemCount > 0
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

        val mediaItems = tracks.map(::toMediaItem)

        player.setMediaItems(mediaItems, startIndex, 0L)
        player.shuffleModeEnabled = shuffle
        player.prepare()
        player.play()
    }

    fun restoreTracks(
        tracks: List<AudioTrack>,
        startIndex: Int,
        positionMs: Long
    ) {
        val player = controller ?: return
        if (tracks.isEmpty() || startIndex !in tracks.indices) return

        val mediaItems = tracks.map(::toMediaItem)

        player.setMediaItems(
            mediaItems,
            startIndex,
            positionMs.coerceAtLeast(0L)
        )
        player.prepare()
    }

    private fun toMediaItem(track: AudioTrack): MediaItem =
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
        controller?.seekToPrevious()
    }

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