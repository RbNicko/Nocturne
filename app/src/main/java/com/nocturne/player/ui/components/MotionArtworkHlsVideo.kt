package com.nocturne.player.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.ui.PlayerView
import android.view.LayoutInflater
import com.nocturne.player.R
import com.nocturne.player.data.artwork.MotionArtworkHlsStorage
import androidx.media3.common.StreamKey

@OptIn(UnstableApi::class)
@Composable
internal fun MotionArtworkHlsVideo(
    playlistUrl: String,
    streamKeys: List<StreamKey>,
    modifier: Modifier = Modifier
)   {
    val context = LocalContext.current

    val exoPlayer = remember(playlistUrl, streamKeys) {
        val storage = MotionArtworkHlsStorage.getInstance(context)

        val mediaSourceFactory = HlsMediaSource.Factory(
            storage.cacheDataSourceFactory
        )

        val mediaItem = MediaItem.Builder()
            .setUri(playlistUrl)
            .setStreamKeys(streamKeys)
            .build()

        val mediaSource = mediaSourceFactory.createMediaSource(
            mediaItem
        )

        ExoPlayer.Builder(context).build().apply {
            setMediaSource(mediaSource)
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
                .inflate(
                    R.layout.motion_artwork_player,
                    null,
                    false
                ) as PlayerView

            playerView.setPlayer(exoPlayer)
            playerView
        },
        update = { playerView ->
            playerView.setPlayer(exoPlayer)
        },
        modifier = modifier
    )
}