package com.nocturne.player

import android.net.Uri

fun NocturneViewModel.loadVideo(
    uri: Uri,
    startPositionMs: Long = 0L,
    playWhenReady: Boolean = false
) {
    videoPlaybackController.setVideo(
        uri = uri,
        startPositionMs = startPositionMs,
        playWhenReady = playWhenReady
    )
}

fun NocturneViewModel.playVideo() {
    videoPlaybackController.play()
}

fun NocturneViewModel.pauseVideo() {
    videoPlaybackController.pause()
}

fun NocturneViewModel.currentAudioPositionMs(): Long =
    playbackController.currentPosition()

fun NocturneViewModel.resumeVideoSynchronized(offsetMs: Long) {
    val targetVideoPosition = (
        playbackController.currentPosition() - offsetMs
    ).coerceAtLeast(0L)

    videoPlaybackController.seekTo(targetVideoPosition)
    videoPlaybackController.play()
}

fun NocturneViewModel.seekVideoTo(positionMs: Long) {
    videoPlaybackController.seekTo(positionMs)
}

fun NocturneViewModel.synchronizeVideoTo(
    targetPositionMs: Long,
    toleranceMs: Long = 1000L
) {
    videoPlaybackController.synchronizeTo(
        targetPositionMs,
        toleranceMs
    )
}

fun NocturneViewModel.forceSynchronizeVideoTo(targetPositionMs: Long) {
    videoPlaybackController.forceSynchronizeTo(targetPositionMs)
}

fun NocturneViewModel.setVideoPlaybackSpeed(speed: Float) {
    videoPlaybackController.setPlaybackSpeed(speed)
}

fun NocturneViewModel.resetVideoPlaybackSpeed() {
    videoPlaybackController.resetPlaybackSpeed()
}

fun NocturneViewModel.clearVideo() {
    videoPlaybackController.clearVideo()
}
