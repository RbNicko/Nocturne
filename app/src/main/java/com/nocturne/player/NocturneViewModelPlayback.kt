package com.nocturne.player

private const val MAX_RESUME_AGE_MS = 60L * 24 * 60 * 60 * 1000

internal fun NocturneViewModel.persistCurrentPlayback() {
    val state = playbackState.value

    if (!state.hasMedia) return

    val trackId = state.mediaId?.toLongOrNull() ?: return
    val position = playbackController.currentPosition()

    settingsStore.saveLastPlayback(
        trackId = trackId,
        positionMs = position,
        durationMs = state.durationMs
    )
}

internal fun NocturneViewModel.restoreLastPlaybackIfNeeded() {
    if (lastPlaybackRestored) return
    if (!hasLoadedLibrary) return

    lastPlaybackRestored = true

    val saved = settingsStore.getLastPlayback() ?: return

    if (System.currentTimeMillis() - saved.savedAt > MAX_RESUME_AGE_MS) {
        return
    }

    if (playbackState.value.hasMedia || playbackController.hasMedia()) return

    val tracksSnapshot = tracks
    val startIndex = tracksSnapshot.indexOfFirst { it.id == saved.trackId }

    if (startIndex < 0) {
        settingsStore.clearLastPlayback()
        return
    }

    val duration = tracksSnapshot[startIndex].duration
        .takeIf { it > 0L }
        ?: saved.durationMs

    val position = if (
        duration > 0L &&
        saved.positionMs >= duration - 3_000L
    ) {
        0L
    } else {
        saved.positionMs.coerceAtLeast(0L)
    }

    runWhenConnected {
        if (playbackController.hasMedia()) return@runWhenConnected

        playbackController.restoreTracks(
            tracks = tracksSnapshot,
            startIndex = startIndex,
            positionMs = position
        )
    }
}
