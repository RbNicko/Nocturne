package com.nocturne.player.data.artwork

data class AlbumArtwork(
    val artist: String,
    val album: String,
    val year: Int? = null,
    val staticArtworkUri: String? = null,
    val animatedArtworkUri: String? = null,
    val artworkType: ArtworkType = ArtworkType.STATIC,
    val source: String? = null
)

enum class ArtworkType {
    STATIC,
    GIF,
    VIDEO
}