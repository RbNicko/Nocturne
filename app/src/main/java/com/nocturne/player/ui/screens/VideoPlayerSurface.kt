package com.nocturne.player.ui.screens

import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer

@Composable
fun VideoPlayerSurface(
    player: ExoPlayer,
    modifier: Modifier = Modifier
) {
    AndroidView(
        factory = { context ->
            SurfaceView(context).apply {
                player.setVideoSurfaceView(this)
            }
        },
        modifier = modifier,
        onRelease = { surfaceView ->
            player.clearVideoSurfaceView(surfaceView)
        }
    )
}