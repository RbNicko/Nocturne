package com.nocturne.player

import android.app.Application
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.nocturne.player.data.AlbumInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun NocturneViewModel.openAlbum(album: AlbumInfo) {
    selectedAlbum = album
    motionArtworkItems = emptyList()
    motionArtworkImportError = null
    loadMotionArtwork(album)
}

fun NocturneViewModel.closeAlbum() {
    selectedAlbum = null
}

fun NocturneViewModel.loadMotionArtwork(album: AlbumInfo) {
    viewModelScope.launch {
        isMotionArtworkLoading = true

        try {
            val result = withContext(Dispatchers.IO) {
                motionArtworkRepository.getForAlbum(
                    artist = album.artist,
                    album = album.title
                )
            }

            if (
                selectedAlbum?.artist == album.artist &&
                selectedAlbum?.title == album.title
            ) {
                motionArtworkItems = result
            }
        } finally {
            isMotionArtworkLoading = false
        }
    }
}

fun NocturneViewModel.importMotionArtworks(
    artworks: List<Pair<Uri, String>>,
    album: AlbumInfo
) {
    if (artworks.isEmpty()) return

    viewModelScope.launch {
        isMotionArtworkLoading = true
        motionArtworkImportError = null

        var importedCount = 0
        var failedCount = 0

        try {
            withContext(Dispatchers.IO) {
                artworks.forEach { (uri, format) ->
                    try {
                        motionArtworkRepository.importArtwork(
                            uri = uri,
                            artist = album.artist,
                            album = album.title,
                            format = format
                        )
                        importedCount++
                    } catch (error: Exception) {
                        if (error is kotlinx.coroutines.CancellationException) {
                            throw error
                        }
                        failedCount++
                    }
                }
            }

            if (failedCount > 0) {
                motionArtworkImportError = getApplication<Application>().getString(
                    R.string.motion_import_result,
                    importedCount,
                    failedCount
                )
            }
        } catch (error: Exception) {
            if (error is kotlinx.coroutines.CancellationException) {
                throw error
            }

            motionArtworkImportError = error.message
                ?: getApplication<Application>().getString(R.string.motion_import_error)
        } finally {
            try {
                val result = withContext(Dispatchers.IO) {
                    motionArtworkRepository.getForAlbum(
                        album.artist,
                        album.title
                    )
                }

                if (
                    selectedAlbum?.artist == album.artist &&
                    selectedAlbum?.title == album.title
                ) {
                    motionArtworkItems = result
                }
            } finally {
                isMotionArtworkLoading = false
            }
        }
    }
}

fun NocturneViewModel.setPrimaryMotionArtwork(id: Long, album: AlbumInfo) {
    viewModelScope.launch {
        isMotionArtworkLoading = true

        try {
            withContext(Dispatchers.IO) {
                motionArtworkRepository.setPrimary(id)
            }

            loadMotionArtwork(album)
        } finally {
            isMotionArtworkLoading = false
        }
    }
}

fun NocturneViewModel.deleteMotionArtwork(id: Long, album: AlbumInfo) {
    viewModelScope.launch {
        isMotionArtworkLoading = true

        try {
            withContext(Dispatchers.IO) {
                motionArtworkRepository.deleteArtwork(id)
            }

            loadMotionArtwork(album)
        } finally {
            isMotionArtworkLoading = false
        }
    }
}
