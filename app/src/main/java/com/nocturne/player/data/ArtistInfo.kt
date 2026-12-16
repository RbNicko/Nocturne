package com.nocturne.player.data

data class ArtistInfo(
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val albums: List<String>,

    val featuredAlbums: List<AlbumInfo> = emptyList()
)