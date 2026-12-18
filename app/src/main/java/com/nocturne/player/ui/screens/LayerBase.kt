
package com.nocturne.player.ui.screens

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.nocturne.player.ui.components.SmokeBackground
import kotlin.math.abs
import kotlin.math.max
import com.nocturne.player.data.MotionArtworkEntity
import com.nocturne.player.data.artwork.MotionArtworkHlsState

@Composable
internal fun PlayerBackgroundLayer(
    artworkUri: Uri?,
    motionArtwork: MotionArtworkEntity?,
    motionArtworkHlsState: MotionArtworkHlsState,
    scrimColor: Color,
    palette: List<Color>,
    isPlaying: Boolean,
    tiltX: () -> Float,
    tiltY: () -> Float,
    parallaxX: Float,
    parallaxY: Float,
    coverDragX: () -> Float,
    screenWidthPx: Int,
    showCover: Boolean = true
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tiltX() * parallaxX + coverDragX() * 0.5f
                    translationY = tiltY() * parallaxY
                    scaleX = 1.06f
                    scaleY = 1.06f
                    alpha = 1f - (abs(coverDragX()) / max(screenWidthPx, 1)) * 0.5f
                }
        ) {
            if (showCover) {
                Crossfade(
                    targetState = artworkUri,
                    animationSpec = tween(durationMillis = 500),
                    label = "cover"
                ) { uri ->
                    CoverLayer(
                        artworkUri = uri,
                        motionArtwork = motionArtwork,
                        motionArtworkHlsState = motionArtworkHlsState,
                        fallbackColor = scrimColor
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimColor)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.50f to Color.Transparent,
                        0.70f to scrimColor.copy(alpha = 0.60f),
                        1f to scrimColor.copy(alpha = 0.96f)
                    )
                )
        )

        SmokeBackground(
            colors = palette,
            isPlaying = isPlaying,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.58f)
        )
    }
}