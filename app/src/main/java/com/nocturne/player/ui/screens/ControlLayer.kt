package com.nocturne.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings


@Composable
internal fun PlayerHeaderLayer(
    album: String,
    immersive: Boolean,
    immersiveLyrics: Boolean,
    videoMode: Boolean,
    videoAssigned: Boolean,
    onSelectVideo: () -> Unit,
    onOpenVideoOffset: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var optionsExpanded by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = !immersive,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Espacio fijo para el botón izquierdo.
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCircleButton(
                    icon = if (immersiveLyrics) {
                        Icons.AutoMirrored.Filled.ArrowBack
                    } else {
                        Icons.Filled.KeyboardArrowDown
                    },
                    contentDescription = "Volver",
                    onClick = onBack,
                    size = 52.dp,
                    fill = DarkGlassFill
                )
            }

            // Espacio central independiente de los botones.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!immersiveLyrics) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "NOW PLAYING",
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Text(
                            text = album,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Espacio fijo para el botón derecho.
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!immersiveLyrics) {
                    Box {
                        GlassCircleButton(
                            icon = Icons.Filled.MoreVert,
                            contentDescription = "Más opciones",
                            onClick = { optionsExpanded = true },
                            size = 52.dp,
                            fill = DarkGlassFill
                        )

                        DropdownMenu(
                            expanded = optionsExpanded,
                            onDismissRequest = { optionsExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Ir a artista") },
                                enabled = false,
                                onClick = {}
                            )
                            DropdownMenuItem(
                                text = { Text("Ir a álbum") },
                                enabled = false,
                                onClick = {}
                            )
                            DropdownMenuItem(
                                text = { Text("Información de la canción") },
                                enabled = false,
                                onClick = {}
                            )
                            if (videoMode) {
                                DropdownMenuItem(
                                    text = { Text("Fuente") },
                                    onClick = {
                                        optionsExpanded = false
                                        onSelectVideo()
                                    }
                                )
                                if (videoAssigned) {
                                    DropdownMenuItem(
                                        text = { Text("Offset") },
                                        onClick = {
                                            optionsExpanded = false
                                            onOpenVideoOffset()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
internal fun PlayerControlsLayer(
    playback: PlaybackUiState,
    positionMs: () -> Long,
    progress: () -> Float,
    qualityLabel: String?,
    isFavorite: Boolean,
    dragFraction: Float?,
    seekColor: Color,
    waveColors: List<Color>,
    showLyrics: Boolean,
    videoMode: Boolean,
    showMiniLyricsPreview: Boolean,
    lyricsState: com.nocturne.player.data.LyricsUiState,
    lyricsAnimationSettings: LyricsAnimationSettings,
    immersive: Boolean,
    immersiveLyrics: Boolean,
    onDragChange: (Float?) -> Unit,
    onSeek: (Long) -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleLyrics: () -> Unit,
    onExitLyrics: () -> Unit,
    onShowQuality: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onVolumeClick: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onTick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !immersive && !immersiveLyrics,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 }
    ) {
        Column {

            // TÃ­tulo, artista y botones.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    MiniLyricsPreview(
                        lyricsState = lyricsState,
                        positionMs = positionMs(),
                        visible = !showLyrics && showMiniLyricsPreview,
                        lyricsAnimationSettings = lyricsAnimationSettings,
                        modifier = Modifier.fillMaxWidth()
                    )

                    MarqueeTitle(text = playback.title)

                    Text(
                        text = playback.artist,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

               if (showLyrics) {
                   GlassCircleButton(
                       icon = Icons.Filled.FormatQuote,
                       contentDescription = "Volver a la portada",
                       onClick = {
                           onTick()
                           onExitLyrics()
                       },
                        size = 48.dp,
                        fill = DarkGlassFill
                    )
                } else {
                    GlassCircleButton(
                        icon = if (isFavorite) {
                            Icons.Filled.Favorite
                        } else {
                            Icons.Filled.FavoriteBorder
                        },
                        contentDescription = "Favorita",
                        onClick = {
                            onTick()
                            onToggleFavorite()
                        },
                        size = 48.dp,
                        tint = if (isFavorite) {
                            Color(0xFFFF5C7C)
                        } else {
                            Color.White
                        }
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                GlassCircleButton(
                    icon = if (showLyrics) {
                       Icons.Filled.Fullscreen
                    } else {
                        Icons.Filled.FormatQuote
                    },
                    contentDescription = if (showLyrics) {
                       "Letras a pantalla completa"
                    } else {
                        "Letra"
                    },
                    onClick = {
                        onTick()
                        onToggleLyrics()
                    },
                    size = 48.dp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Barra de progreso y tiempos.
            SeekBar(
                progress = progress,
                dragFraction = dragFraction,
                onDragChange = onDragChange,
                onSeek = { fraction ->
                    onSeek((fraction * playback.durationMs).toLong())
                },
                color = seekColor,
                waveColors = waveColors,
                isPlaying = playback.isPlaying,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            TimeLabels(
                positionMs = positionMs,
                durationMs = playback.durationMs,
                dragFraction = dragFraction,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            // Calidad de audio.
            if (qualityLabel != null) {
                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(DarkGlassFill)
                            .border(1.dp, GlassBorder, CircleShape)
                            .clickable {
                                onTick()
                                onShowQuality()
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = qualityLabel,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Controles principales.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCircleButton(
                    icon = Icons.Filled.SkipPrevious,
                    contentDescription = "Anterior",
                    onClick = {
                        onTick()
                        onPrevious()
                    },
                    size = 58.dp,
                    iconSize = 26.dp
                )

                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    onClick = {
                        onTick()
                        onTogglePlayPause()
                    }
                ) {
                    Icon(
                        imageVector = if (playback.isPlaying) {
                            Icons.Filled.Pause
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = if (playback.isPlaying) "Pause" else "Play",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                GlassCircleButton(
                    icon = Icons.Filled.SkipNext,
                    contentDescription = "Siguiente",
                    onClick = {
                        onTick()
                        onNext()
                    },
                    size = 58.dp,
                    iconSize = 26.dp
                )
            }

            Spacer(modifier = Modifier.height(13.dp))

            // Aleatorio, volumen | video, repetir.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(51.dp),
                    onClick = {
                        onTick()
                        onToggleShuffle()
                    }
                ) {
                    IconWithDot(
                        icon = Icons.Filled.Shuffle,
                        contentDescription = "Aleatorio",
                        active = playback.shuffle
                    )
                }

                GlassPill(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(51.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                onTick()
                                onVolumeClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Volumen",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(20.dp)
                            .background(Color.White.copy(alpha = 0.25f))
                    )

                    // Cambio entre mÃºsica y videoclip: todavÃ­a sin funciÃ³n.
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable {
                                onTick()
                                onToggleVideoMode()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SmartDisplay,
                            contentDescription = "Video",
                            tint = if (videoMode) Accent else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                GlassPill(
                    modifier = Modifier
                        .weight(1f)
                        .height(51.dp),
                    onClick = {
                        onTick()
                        onCycleRepeat()
                    }
                ) {
                    IconWithDot(
                        icon = if (
                            playback.repeatMode == Player.REPEAT_MODE_ONE
                        ) {
                            Icons.Filled.RepeatOne
                        } else {
                            Icons.Filled.Repeat
                        },
                        contentDescription = "Repetir",
                        active = playback.repeatMode != Player.REPEAT_MODE_OFF
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
