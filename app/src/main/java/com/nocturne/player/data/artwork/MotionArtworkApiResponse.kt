package com.nocturne.player.data.artwork

data class MotionArtworkApiResponse(
    val url: String,
    val urlTall: String?,
    val artist: String,
    val album: String,
    val isCached: Boolean
)