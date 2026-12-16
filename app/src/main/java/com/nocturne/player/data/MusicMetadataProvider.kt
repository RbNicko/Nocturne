package com.nocturne.player.data

data class RemoteAlbumMetadata(
    val releaseYear: Int? = null,
    val genre: String? = null,
    val artworkUrl: String? = null
)

data class RemoteArtistMetadata(
    val biography: String? = null,
    val imageUrl: String? = null,
    val bannerUrl: String? = null
)

interface MusicMetadataProvider {
    suspend fun findAlbumMetadata(
        artist: String,
        album: String
    ): RemoteAlbumMetadata?

    suspend fun findArtistMetadata(
        artist: String
    ): RemoteArtistMetadata?
}
