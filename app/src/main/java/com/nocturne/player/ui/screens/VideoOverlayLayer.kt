package com.nocturne.player.ui.screens

import android.net.Uri
import android.view.View
import android.widget.VideoView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private const val UNIVERSAL_VIDEO_LEAD_MS = 700L

/** Video visual colocado sobre la portada y debajo de los controles del reproductor. */
@Composable
internal fun VideoOverlayLayer(
    videoUri: Uri?,
    isPlaying: Boolean,
    visible: Boolean,
    audioPositionMs: () -> Long,
    offsetMs: Long = 0L,
    onVideoUnavailable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val videoView = remember { VideoViewHolder() }
    var isVideoPrepared by remember(videoUri) { mutableStateOf(false) }
    var isVideoSyncing by remember(videoUri) { mutableStateOf(false) }
    val videoAlpha by animateFloatAsState(
        targetValue = if (isVideoPrepared && visible) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "videoFadeIn"
    )
    val latestIsPlaying = rememberUpdatedState(isPlaying)
    val latestVisible = rememberUpdatedState(visible)
    val latestAudioPositionMs = rememberUpdatedState(audioPositionMs)
    val latestOnVideoUnavailable = rememberUpdatedState(onVideoUnavailable)
    val latestOnSyncingChanged = rememberUpdatedState<(Boolean) -> Unit> {
        isVideoSyncing = it
    }

    LaunchedEffect(videoView, videoUri, isPlaying) {
        if (videoView.prepared && !videoView.seeking) {
            videoView.view?.let { view ->
                if (isPlaying && !view.isPlaying) view.start()
                if (!isPlaying && view.isPlaying) view.pause()
            }
        }
    }

    // Solo resincroniza después de un salto real de posición (seek o cambio de
    // pista). Buscar de nuevo durante el arranque hace que VideoView repita frames.
    LaunchedEffect(videoView, videoUri, visible, offsetMs) {
        if (visible && videoView.prepared) {
            val target = (latestAudioPositionMs.value.invoke() + UNIVERSAL_VIDEO_LEAD_MS - offsetMs)
                .coerceAtLeast(0L)
            videoView.view?.let { view ->
                requestVideoSeek(
                    videoView,
                    view,
                    target.toInt(),
                    latestIsPlaying.value,
                    latestOnSyncingChanged.value
                )
            }
        }
    }

    LaunchedEffect(videoView, videoUri, visible, offsetMs) {
        if (visible) {
            while (true) {
                delay(750)
                if (videoView.prepared) {
                    val target = (
                        latestAudioPositionMs.value.invoke() + UNIVERSAL_VIDEO_LEAD_MS - offsetMs
                    )
                        .coerceAtLeast(0L)
                    videoView.view?.let { view ->
                        if (!videoView.seeking &&
                            kotlin.math.abs(view.currentPosition.toLong() - target) > 1_200L
                        ) {
                            requestVideoSeek(
                                videoView,
                                view,
                                target.toInt(),
                                latestIsPlaying.value,
                                latestOnSyncingChanged.value
                            )
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(videoView) {
        onDispose {
            videoView.view?.stopPlayback()
            videoView.view = null
            videoView.prepared = false
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (visible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f))
            )
        }

        if (videoUri != null) {
            AndroidView(
                factory = { context ->
                    VideoView(context).also { view ->
                        videoView.view = view
                        videoView.prepared = false
                        view.visibility = if (visible) View.VISIBLE else View.INVISIBLE
                        view.tag = videoUri
                        view.setOnPreparedListener { player ->
                            player.setVolume(0f, 0f)
                            player.setOnSeekCompleteListener {
                                videoView.seeking = false
                                latestOnSyncingChanged.value(false)
                                if (videoView.resumeAfterSeek && latestIsPlaying.value) {
                                    view.start()
                                } else {
                                    view.pause()
                                }
                                isVideoPrepared = true
                            }
                            videoView.prepared = true
                            val target = (
                                latestAudioPositionMs.value.invoke() +
                                    UNIVERSAL_VIDEO_LEAD_MS - offsetMs
                            )
                                .coerceAtLeast(0L)
                                .toInt()
                            requestVideoSeek(
                                videoView,
                                view,
                                target,
                                latestIsPlaying.value,
                                latestOnSyncingChanged.value
                            )
                            view.visibility = if (latestVisible.value) {
                                View.VISIBLE
                            } else {
                                View.INVISIBLE
                            }
                        }
                        view.setOnErrorListener { _, _, _ ->
                            latestOnVideoUnavailable.value.invoke()
                            true
                        }
                        view.setVideoURI(videoUri)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .offset(y = (-84).dp)
                    .graphicsLayer { alpha = videoAlpha },
                update = { view ->
                    videoView.view = view
                    view.visibility = if (latestVisible.value) {
                        View.VISIBLE
                    } else {
                        View.INVISIBLE
                    }
                    if (view.tag != videoUri) {
                        videoView.prepared = false
                        view.stopPlayback()
                        view.tag = videoUri
                        view.setVideoURI(videoUri)
                    }
                    if (videoView.prepared && !videoView.seeking) {
                        if (latestIsPlaying.value && !view.isPlaying) view.start()
                        if (!latestIsPlaying.value && view.isPlaying) view.pause()
                    }
                }
            )

            if (visible && isVideoPrepared && isVideoSyncing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.24f))
                )
            }
        }
    }
}

private class VideoViewHolder {
    var view: VideoView? = null
    var prepared: Boolean = false
    var seeking: Boolean = false
    var resumeAfterSeek: Boolean = false
}

private fun requestVideoSeek(
    holder: VideoViewHolder,
    view: VideoView,
    targetMs: Int,
    resumeAfterSeek: Boolean,
    onSyncingChanged: (Boolean) -> Unit
) {
    holder.seeking = true
    holder.resumeAfterSeek = resumeAfterSeek
    onSyncingChanged(true)
    view.pause()
    view.seekTo(targetMs)
}
