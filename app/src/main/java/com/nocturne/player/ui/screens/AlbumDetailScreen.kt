package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.ui.theme.*
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.components.StarfieldBackground
import com.nocturne.player.ui.components.SongItem
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.MoreVert

@Composable
fun AlbumDetailScreen(
    album: AlbumInfo,
    onBack: () -> Unit,
    onShuffle: () -> Unit,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    isFavorite: Boolean,
    onPlayTrack: (Int) -> Unit,
    isTrackFavorite: (AudioTrack) -> Boolean,
    onTrackFavorite: (AudioTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val artworkUri = album.tracks.firstOrNull()?.uri

    var showTextColorMenu by remember { mutableStateOf(false) }
    var useDarkAlbumText by remember { mutableStateOf(false) }

    val albumTextColor = if (useDarkAlbumText) {
        Color(0xFF101010)
    } else {
        Color.White
    }

    val albumSecondaryTextColor = if (useDarkAlbumText) {
        Color(0xFF404040)
    } else {
        Color(0xFFE0E0E0)
    }

    StarfieldBackground(
        modifier = modifier.fillMaxSize()
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),

        contentPadding = PaddingValues(bottom = 32.dp)
    ) {

        item {

            // CONTENIDO DEL ÁLBUM

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {


            // BANNER INMERSIVO DEL ÁLBUM

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(450.dp)
                ) {

                // PORTADA
                AlbumArt(
                    artworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 1600,
                    fullQuality = true
                )

                // TRANSICIÓN DE LA PORTADA AL FONDO
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(y = 5.dp)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to SurfaceDark.copy(alpha = 0.0f),
                                    0.40f to SurfaceDark.copy(alpha = 0.05f),
                                    0.60f to Background.copy(alpha = 0.18f),
                                    0.75f to Background.copy(alpha = 0.48f),
                                    0.90f to Background.copy(alpha = 0.82f),
                                    1.0f to Background
                                )
                            )
                        )
                )

                // REGRESAR
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Volver",
                        tint = TextPrimary
                    )
                }


                // OPCIONES DE COLOR DEL TEXTO
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(start = 12.dp, top = 36.dp)
                ) {
                    IconButton(
                        onClick = { showTextColorMenu = true }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Opciones de color",
                            tint = TextPrimary
                        )
                    }

                    DropdownMenu(
                        expanded = showTextColorMenu,
                        onDismissRequest = { showTextColorMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(Color.White, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Texto blanco")
                                }
                            },
                            onClick = {
                                useDarkAlbumText = false
                                showTextColorMenu = false
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(Color(0xFF101010), CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text("Texto negro")
                                }
                            },
                            onClick = {
                                useDarkAlbumText = true
                                showTextColorMenu = false
                            }
                        )
                    }
                }


                // INFORMACIÓN DEL ÁLBUM
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .padding(bottom = 45.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = album.title,
                        color = albumTextColor,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = album.artist,
                        color = albumSecondaryTextColor,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(7.dp))

                    // METADATA
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(
                                12.dp,
                                Alignment.CenterHorizontally
                            ),
                            verticalAlignment = Alignment.CenterVertically
                        )   {
                        AlbumMetadataItem(
                            value = album.genre ?: "—",
                            color = albumTextColor,
                        )

                        AlbumMetadataItem(
                            value = album.year?.toString() ?: "—",
                            color = albumTextColor,
                        )

                        AlbumMetadataItem(
                            value = album.audioQuality,
                            color = albumTextColor,
                        )

                        AlbumMetadataItem(
                            value = album.audioFormat,
                            color = albumTextColor,
                        )
                    }
                }
            }

    Spacer(modifier = Modifier.height(3.dp))

    // BOTONES DEL ÁLBUM

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-40).dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {

        // ALEATORIO

        FilledIconButton(
            onClick = onShuffle,
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = SurfaceDark,
                contentColor = TextPrimary
            )
        ) {
            Icon(
                imageVector = Icons.Filled.Shuffle,
                contentDescription = "Reproducción aleatoria",
                modifier = Modifier.size(23.dp)
            )
        }

        Spacer(modifier = Modifier.width(28.dp))

        // REPRODUCIR

        FilledIconButton(
            onClick = onPlay,
            modifier = Modifier.size(60.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = TextPrimary,
                contentColor = Background
            )
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Reproducir álbum",
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.width(28.dp))

        // FAVORITO

        FilledIconButton(
            onClick = onFavorite,
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = SurfaceDark,
                contentColor = TextPrimary
            )
        ) {
            Icon(
                imageVector = if (isFavorite) {
                    Icons.Filled.Favorite
                } else {
                    Icons.Filled.FavoriteBorder
                },
                contentDescription = "Favorito",
                modifier = Modifier.size(23.dp)
            )
        }
    }
        Spacer(modifier = Modifier.height(28.dp))

                    // LISTA DE CANCIONES

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "CANCIONES",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // ESPACIO RESERVADO PARA ORGANIZAR
                        Text(
                            text = "ORGANIZAR",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                   album.tracks.forEachIndexed { index, track ->
                       Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                           SongItem(
                               title = track.title,
                               artist = track.artist,
                               symbol = track.title.take(1).uppercase().ifBlank { "♪" },
                               artworkUri = track.uri,
                               onClick = { onPlayTrack(index) },
                               isFavorite = isTrackFavorite(track),
                               onFavoriteClick = { onTrackFavorite(track) }
                           )
                       }
                   }
                }
            }
        }
    }

@Composable
private fun AlbumMetadataItem(
    value: String,
    color: Color = TextPrimary,
    modifier: Modifier = Modifier
) {
    Text(
        text = value,
        color = color,
        fontSize = 13.sp,
        fontWeight = FontWeight.Normal,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}
