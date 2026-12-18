package com.nocturne.player

import android.app.Application
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.lifecycle.viewModelScope
import com.nocturne.player.data.ArtworkLoader
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.data.FavoriteEntity
import com.nocturne.player.data.LibraryOrganizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

fun NocturneViewModel.onPermissionResult(granted: Boolean) {
    hasPermission = granted
    if (granted) {
        loadLibraryIfNeeded()
    }
}

internal fun NocturneViewModel.loadLibraryIfNeeded() {
    if (hasLoadedLibrary || isLoading || !hasPermission) return

    viewModelScope.launch {
        isLoading = true

        try {
            val saved = repository.getSavedTracks()

            val loaded = if (saved.isNotEmpty()) {
                saved
            } else {
                repository.scanAndSaveTracks(
                    getApplication<Application>(),
                    excludedFolders
                )
            }

            applyLibrary(loaded)
            hasLoadedLibrary = true
            restoreLastPlaybackIfNeeded()

        } finally {
            isLoading = false
        }

        if (rescanRequested) {
            rescanRequested = false
            refreshLibrary()
        }
    }
}

fun NocturneViewModel.refreshLibrary() {
    if (isLoading) {
        rescanRequested = true
        return
    }

    viewModelScope.launch {
        isLoading = true

        try {
            val scanned = repository.scanAndSaveTracks(
                getApplication<Application>(),
                excludedFolders
            )

            applyLibrary(scanned)
            hasLoadedLibrary = true
            restoreLastPlaybackIfNeeded()

        } finally {
            isLoading = false
        }

        if (rescanRequested) {
            rescanRequested = false
            refreshLibrary()
        }
    }
}

private suspend fun NocturneViewModel.applyLibrary(newTracks: List<AudioTrack>) {
    val (newArtists, newAlbums) = withContext(Dispatchers.Default) {
        val organizedAlbums = LibraryOrganizer.getAlbums(newTracks)

        LibraryOrganizer.getArtists(newTracks, organizedAlbums) to
            organizedAlbums
    }

    tracks = newTracks
    artists = newArtists
    albums = newAlbums

    viewModelScope.launch(Dispatchers.Default) {
        ArtworkLoader.preload(
            getApplication<Application>(),
            newTracks.take(60).map { it.uri },
            192
        )
    }
}

fun NocturneViewModel.loadTopTracks() {
    val period = selectedTopPeriod

    viewModelScope.launch {
        isTopLoading = true

        try {
            val result = when (period) {
                0 -> repository.getTopDailyTracks()
                1 -> repository.getTopWeeklyTracks()
                2 -> repository.getTopMonthlyTracks()
                3 -> repository.getTopYearlyTracks()
                else -> repository.getTopAllTimeTracks()
            }
            if (period == selectedTopPeriod) {
                topTracks = result
            }
        } finally {
            if (period == selectedTopPeriod) {
                isTopLoading = false
            }
        }
    }
}

fun NocturneViewModel.selectTopPeriod(period: Int) {
    selectedTopPeriod = period
    loadTopTracks()
}

fun NocturneViewModel.selectPlaybackPeriod(period: Int) {
    selectedPlaybackPeriod = period.coerceIn(0, 3)
    loadPlaybackTimeDistribution()
}

fun NocturneViewModel.loadPlaybackTimeDistribution() {
    val period = selectedPlaybackPeriod
    viewModelScope.launch {
        val distribution = repository.getPlaybackTimeDistribution(period)
        if (period == selectedPlaybackPeriod) {
            playbackTimeDistribution = distribution
        }
    }
}

fun NocturneViewModel.updateSearchText(text: String) {
    searchText = text
}

fun NocturneViewModel.selectLibrarySection(index: Int) {
    selectedLibrarySection = index
}

fun NocturneViewModel.openExcludedFolders() {
    showExcludedFolders = true
}

fun NocturneViewModel.closeExcludedFolders() {
    showExcludedFolders = false
}

fun NocturneViewModel.addExcludedFolder(treeUri: Uri): Boolean {
    val documentId = runCatching {
        DocumentsContract.getTreeDocumentId(treeUri)
    }.getOrNull() ?: return false
    val path = documentId
        .substringAfter(":", "")
        .trim('/')

    if (path.isEmpty()) return false

    updateExcludedFolders(excludedFolders + "$path/")
    return true
}

fun NocturneViewModel.removeExcludedFolder(folder: String) {
    updateExcludedFolders(excludedFolders - folder)
}

private fun NocturneViewModel.updateExcludedFolders(folders: Set<String>) {
    settingsStore.setExcludedFolders(folders)
    excludedFolders = folders
    refreshLibrary()
}

fun NocturneViewModel.albumFavoriteId(album: com.nocturne.player.data.AlbumInfo): String =
    "album:${album.artist.trim().lowercase()}|${album.title.trim().lowercase()}"

fun NocturneViewModel.toggleTrackFavorite(track: AudioTrack) {
    val trackId = track.id.toString()
    val alreadyFavorite = favoriteTracks.value.any { it.itemId == trackId }

    viewModelScope.launch {
        if (alreadyFavorite) {
            repository.removeFavorite("track", trackId)
        } else {
            repository.addFavorite(
                FavoriteEntity(
                    type = "track",
                    itemId = trackId,
                    title = track.title,
                    artist = track.artist
                )
            )
        }
    }
}

fun NocturneViewModel.toggleAlbumFavorite(album: com.nocturne.player.data.AlbumInfo) {
    val albumId = albumFavoriteId(album)
    val alreadyFavorite = favoriteAlbums.value.any { it.itemId == albumId }

    viewModelScope.launch {
        if (alreadyFavorite) {
            repository.removeFavorite("album", albumId)
        } else {
            repository.addFavorite(
                FavoriteEntity(
                    type = "album",
                    itemId = albumId,
                    title = album.title,
                    artist = album.artist
                )
            )
        }
    }
}

fun NocturneViewModel.refreshStorageUsage() {
    val tracksSnapshot = tracks
    viewModelScope.launch {
        val (libraryBytes, cacheBytes, deviceBytes) = withContext(Dispatchers.IO) {
            val resolver = getApplication<Application>().contentResolver
            val librarySize = tracksSnapshot.sumOf { track ->
                runCatching {
                    resolver.query(
                        track.uri,
                        arrayOf(OpenableColumns.SIZE),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getLong(0).coerceAtLeast(0L) else 0L
                    } ?: 0L
                }.getOrDefault(0L)
            }

            val appContext = getApplication<Application>().applicationContext
            val diskCacheSize = directorySize(appContext.cacheDir) +
                (appContext.externalCacheDir?.let(::directorySize) ?: 0L)
            val deviceSize = StatFs(Environment.getDataDirectory().path).totalBytes
            Triple(librarySize, diskCacheSize, deviceSize)
        }

        musicLibrarySizeBytes = libraryBytes
        appCacheSizeBytes = cacheBytes
        totalDeviceStorageBytes = deviceBytes
    }
}

private fun directorySize(directory: File): Long {
    if (directory.isFile) return directory.length().coerceAtLeast(0L)
    return directory.listFiles()?.sumOf(::directorySize) ?: 0L
}
