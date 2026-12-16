
package com.nocturne.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VideoPlaybackState(
    val hasVideo: Boolean = false,
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val errorMessage: String? = null,
    val aspectRatio: Float = 16f / 9f
)

class VideoPlaybackController(context: Context) {

    private val appContext = context.applicationContext

    val player: ExoPlayer = ExoPlayer.Builder(appContext).build().apply {
        volume = 0f

        trackSelectionParameters = trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .build()
    }

    private val _state = MutableStateFlow(VideoPlaybackState())
    val state: StateFlow<VideoPlaybackState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {

        override fun onPlaybackStateChanged(playbackState: Int) {
            publishState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            publishState()
        }

        override fun onMediaItemTransition(
            mediaItem: MediaItem?,
            reason: Int
        ) {
            publishState()
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
        publishState()
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(
                isReady = false,
                isPlaying = false,
                errorMessage = error.message
                    ?: appContext.getString(R.string.video_play_error)
            )
        }
    }

    init {
        player.addListener(playerListener)
    }

    private fun publishState() {
        val hasVideo = player.mediaItemCount > 0
        val videoSize = player.videoSize

        val calculatedRatio = if (
            videoSize.width > 0 && videoSize.height > 0
        ) {
            val ratio = (
                videoSize.width.toFloat() *
                videoSize.pixelWidthHeightRatio
            ) / videoSize.height.toFloat()

            if (
                videoSize.unappliedRotationDegrees == 90 ||
                videoSize.unappliedRotationDegrees == 270
            ) {
                1f / ratio
            } else {
                ratio
            }
        } else {
            16f / 9f
        }

        val aspectRatio = calculatedRatio.takeIf {
            it.isFinite() && it > 0f
        } ?: (16f / 9f)

        _state.value = VideoPlaybackState(
            hasVideo = hasVideo,
            isReady = player.playbackState == Player.STATE_READY,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0L } ?: 0L,
            errorMessage = null,
            aspectRatio = aspectRatio
        )
    }

    fun setVideo(
        uri: Uri,
        startPositionMs: Long = 0L,
        playWhenReady: Boolean = false
    ) {
        val mediaItem = MediaItem.Builder()
            .setUri(uri)
            .build()

        player.playWhenReady = playWhenReady
        player.setMediaItem(
            mediaItem,
            startPositionMs.coerceAtLeast(0L)
        )
        player.prepare()

        publishState()
    }

    fun play() {
        if (player.mediaItemCount > 0) {
            player.play()
        }
    }

    fun pause() {
        player.pause()
    }

    fun seekTo(positionMs: Long) {
        if (player.mediaItemCount > 0) {
            player.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    fun synchronizeTo(
    targetPositionMs: Long,
    toleranceMs: Long = 1000L
) {
    if (player.mediaItemCount == 0) return
    if (player.playbackState != Player.STATE_READY) return

    val target = targetPositionMs.coerceAtLeast(0L)
    val current = player.currentPosition.coerceAtLeast(0L)
    val difference = kotlin.math.abs(current - target)

    if (difference > toleranceMs) {
        player.seekTo(target)
    }
}

    fun forceSynchronizeTo(targetPositionMs: Long) {
        if (player.mediaItemCount == 0) return
        if (player.playbackState != Player.STATE_READY) return

        player.seekTo(targetPositionMs.coerceAtLeast(0L))
    }

    fun setPlaybackSpeed(speed: Float) {
        player.setPlaybackSpeed(speed.coerceIn(0.85f, 1.15f))
    }

    fun resetPlaybackSpeed() {
        player.setPlaybackSpeed(1f)
    }

    fun clearVideo() {
        player.stop()
        player.clearMediaItems()
        player.setPlaybackSpeed(1f)

        _state.value = VideoPlaybackState()
    }

    fun release() {
        player.removeListener(playerListener)
        player.release()
    }
}