package com.nocturne.player.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import java.io.File
import androidx.core.net.toUri
import android.view.LayoutInflater
import com.nocturne.player.R

@OptIn(UnstableApi::class)

@Composable
internal fun MotionArtworkVideo(
    filePath: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val exoPlayer = remember(filePath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(File(filePath).toUri()))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            playWhenReady = true
            prepare()
        }
    }

DisposableEffect(exoPlayer) {
    onDispose {
        exoPlayer.release()
    }
}
    AndroidView(
        factory = { viewContext ->
            val playerView = LayoutInflater.from(viewContext)
                .inflate(R.layout.motion_artwork_player, null, false) as PlayerView

            playerView.setPlayer(exoPlayer)
            playerView
        },
        update = { playerView ->
            playerView.setPlayer(exoPlayer)
        },
        modifier = modifier
    )
}