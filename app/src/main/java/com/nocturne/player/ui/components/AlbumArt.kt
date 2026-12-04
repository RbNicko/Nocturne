package com.nocturne.player.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.nocturne.player.data.ArtworkLoader
import com.nocturne.player.ui.theme.Accent
import kotlinx.coroutines.delay

@Composable
fun rememberArtworkImage(
    artworkUri: Uri?,
    sizePx: Int,
    fullQuality: Boolean = false
): ImageBitmap? {
    val context = LocalContext.current

    val cached = remember(artworkUri, sizePx, fullQuality) {
        artworkUri
            ?.let {
                if (fullQuality) {
                    ArtworkLoader.peekFull(it, sizePx)
                } else {
                    ArtworkLoader.peek(it, sizePx)
                }
            }
            ?.asImageBitmap()
    }

    val bitmap by produceState<ImageBitmap?>(
        initialValue = cached,
        artworkUri,
        sizePx,
        fullQuality
    ) {
        value = cached

        if (cached == null && artworkUri != null) {
            delay(70)

            val loaded = if (fullQuality) {
                ArtworkLoader.loadFull(
                    context.applicationContext,
                    artworkUri,
                    sizePx
                )
            } else {
                ArtworkLoader.load(
                    context.applicationContext,
                    artworkUri,
                    sizePx
                )
            }

            value = loaded?.asImageBitmap()
        }
    }

    return bitmap
}

@Composable
    fun AlbumArt(
        artworkUri: Uri?,
        modifier: Modifier = Modifier,
        sizePx: Int = 192,
        fullQuality: Boolean = false,
        placeholder: @Composable () -> Unit = {}
    ) {
        val bitmap = rememberArtworkImage(
            artworkUri = artworkUri,
            sizePx = sizePx,
            fullQuality = fullQuality
        )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            placeholder()
        }
    }
}

@Composable
fun rememberArtworkPalette(artworkUri: Uri?): List<Color> {
    val context = LocalContext.current

    val colors by produceState(
        initialValue = emptyList<Color>(),
        artworkUri
    ) {
        value = artworkUri?.let {
            ArtworkLoader.paletteColors(context.applicationContext, it)
        } ?: emptyList()
    }

    return colors
}

@Composable
fun rememberArtworkColor(
    artworkUri: Uri?,
    fallback: Color = Accent
): Color {
    val context = LocalContext.current

    val color by produceState(
        initialValue = fallback,
        artworkUri,
        fallback
    ) {
        value = artworkUri?.let {
            ArtworkLoader.dominantColor(context.applicationContext, it)
        } ?: fallback
    }

    return color
}