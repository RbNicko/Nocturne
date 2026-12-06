package com.nocturne.player.data

/** Optional remote metadata that can enrich the local library metadata. */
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

/**
 * Extension point for a future metadata API implementation.
 * Local playback and local tags do not depend on a remote provider.
 */
interface MusicMetadataProvider {
    suspend fun findAlbumMetadata(
        artist: String,
        album: String
    ): RemoteAlbumMetadata?

    suspend fun findArtistMetadata(
        artist: String
    ): RemoteArtistMetadata?
}
