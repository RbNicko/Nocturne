package com.nocturne.player

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.nocturne.player.data.LyricsRepository
import com.nocturne.player.data.LyricsUiState
import kotlinx.coroutines.launch

fun NocturneViewModel.loadLyrics() {
    val mediaId = playbackState.value.mediaId ?: return

    if (lyricsForId == mediaId) return

    val track = tracks.firstOrNull { it.id.toString() == mediaId } ?: return

    lyricsForId = mediaId
    lyricsJob?.cancel()
    lyricsState = LyricsUiState.Loading

    lyricsJob = viewModelScope.launch {
        val allowOnline = onlineLyricsEnabled

        val result = LyricsRepository.load(
            getApplication<Application>(),
            track,
            allowOnline
        )

        lyricsState = if (result.lyrics != null) {
            LyricsUiState.Found(result.lyrics)
        } else {
            LyricsUiState.NotFound(
                onlineDisabled = !allowOnline,
                onlineError = result.networkError
            )
        }
    }
}

fun NocturneViewModel.retryLyrics() {
    lyricsForId = null
    loadLyrics()
}
