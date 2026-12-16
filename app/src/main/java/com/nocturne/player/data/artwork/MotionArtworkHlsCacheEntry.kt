package com.nocturne.player.data.artwork

data class MotionArtworkHlsCacheEntry(
    val artist: String,
    val album: String,
    val playlistUrl: String,
    val variantUrl: String,
    val variantIndex: Int,
    val downloadedAt: Long
)