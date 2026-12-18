package com.nocturne.player.data.artwork

import androidx.media3.common.StreamKey

sealed class MotionArtworkHlsState {

    object Idle : MotionArtworkHlsState()

    object Loading : MotionArtworkHlsState()

    data class Ready(
        val playlistUrl: String,
        val streamKeys: List<StreamKey>
    ) : MotionArtworkHlsState()

    object Unavailable : MotionArtworkHlsState()

    data class Failed(
        val message: String? = null,
        val isNetworkError: Boolean = false
    ) : MotionArtworkHlsState()
}