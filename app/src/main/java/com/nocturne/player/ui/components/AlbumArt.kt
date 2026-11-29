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

/**
 * Devuelve la portada de una canción como imagen, o null mientras carga
 * (o si la canción no tiene). Si ya está en memoria se devuelve al instante.
 */
@Composable
fun rememberArtworkImage(
    artworkUri: Uri?,
    sizePx: Int,
    // true = imagen original en alta calidad (para pantalla completa).
    fullQuality: Boolean = false
): ImageBitmap? {
    val context = LocalContext.current

    // Si la portada ya está en memoria se usa al instante, sin parpadeo.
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
        // Al cambiar de canción se descarta la portada anterior.
        value = cached

        if (cached == null && artworkUri != null) {
            // Pequeña espera: si la fila sale de pantalla enseguida (flick
            // rápido), esta carga se cancela y nunca llega a empezar.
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

/**
 * Muestra la portada de una canción.
 *
 * Mientras carga (o si la canción no tiene portada) se dibuja [placeholder].
 * El tamaño y la forma los define quien la use, con [modifier].
 */
@Composable
fun AlbumArt(
    artworkUri: Uri?,
    modifier: Modifier = Modifier,
    sizePx: Int = 192,
    placeholder: @Composable () -> Unit = {}
) {
    val bitmap = rememberArtworkImage(artworkUri, sizePx)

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

/**
 * Varios colores característicos de la portada (lista vacía mientras se
 * calculan o si la canción no tiene portada).
 */
@Composable
fun rememberArtworkPalette(artworkUri: Uri?): List<Color> {
    val context = LocalContext.current

    // Mientras se calcula la nueva, se conserva la anterior para que
    // el cambio de colores sea gradual.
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

/**
 * Color principal de la portada. Mientras se calcula (o si no hay portada)
 * devuelve [fallback].
 */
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