package com.nocturne.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.R
import com.nocturne.player.ui.theme.*
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings


@Composable
internal fun PlayerHeaderLayer(
    album: String,
    immersive: Boolean,
    immersiveLyrics: Boolean,
    sleepTimerRemainingMs: Long,
    onOpenOptions: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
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
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                GlassCircleButton(
                    icon = if (immersiveLyrics) {
                        skinIcon(Icons.AutoMirrored.Filled.ArrowBack)
                    } else {
                        skinIcon(Icons.Filled.KeyboardArrowDown)
                    },
                    contentDescription = stringResource(R.string.action_back),
                    onClick = onBack,
                    size = 52.dp,
                    fill = DarkGlassFill
                )
            }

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
                            text = stringResource(R.string.player_now_playing),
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

                        if (sleepTimerRemainingMs > 0L) {
                            Text(
                                text = stringResource(
                                    R.string.player_sleep_timer_active,
                                    formatTime(sleepTimerRemainingMs)
                                ),
                                color = Accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!immersiveLyrics) {
                    GlassCircleButton(
                        icon = skinIcon(Icons.Filled.MoreVert),
                        contentDescription = stringResource(R.string.action_more_options),
                        onClick = onOpenOptions,
                        size = 52.dp,
                        fill = DarkGlassFill
                    )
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
    onVolumeButtonBoundsChanged: (Rect) -> Unit = {},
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
                        positionMs = positionMs,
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
                       icon = skinIcon(Icons.Filled.FormatQuote),
                       contentDescription = stringResource(R.string.player_back_to_cover),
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
                            skinIcon(Icons.Filled.Favorite)
                        } else {
                            skinIcon(Icons.Filled.FavoriteBorder)
                        },
                        contentDescription = stringResource(R.string.player_favorite),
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
                       skinIcon(Icons.Filled.Fullscreen)
                    } else {
                        skinIcon(Icons.Filled.FormatQuote)
                    },
                    contentDescription = if (showLyrics) {
                        stringResource(R.string.player_lyrics_fullscreen)
                    } else {
                        stringResource(R.string.player_lyrics)
                    },
                    onClick = {
                        onTick()
                        onToggleLyrics()
                    },
                    size = 48.dp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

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

            if (qualityLabel != null) {
                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val pillShape = skinCircleShape()
                    Row(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(DarkGlassFill)
                            .border(skinBorderWidth, GlassBorder, pillShape)
                            .clickable {
                                onTick()
                                onShowQuality()
                            }
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = skinIcon(Icons.Filled.GraphicEq),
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
                            imageVector = skinIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCircleButton(
                    icon = skinIcon(Icons.Filled.SkipPrevious),
                    contentDescription = stringResource(R.string.player_previous),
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
                            skinIcon(Icons.Filled.Pause)
                        } else {
                            skinIcon(Icons.Filled.PlayArrow)
                        },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = if (playback.isPlaying) {
                            stringResource(R.string.player_pause)
                        } else {
                            stringResource(R.string.player_play)
                        },
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                GlassCircleButton(
                    icon = skinIcon(Icons.Filled.SkipNext),
                    contentDescription = stringResource(R.string.player_next),
                    onClick = {
                        onTick()
                        onNext()
                    },
                    size = 58.dp,
                    iconSize = 26.dp
                )
            }

            Spacer(modifier = Modifier.height(13.dp))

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
                        icon = skinIcon(Icons.Filled.Shuffle),
                        contentDescription = stringResource(R.string.player_shuffle),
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
                            .onGloballyPositioned {
                                onVolumeButtonBoundsChanged(it.boundsInRoot())
                            }
                            .clickable {
                                onTick()
                                onVolumeClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = skinIcon(Icons.Filled.VolumeUp),
                            contentDescription = stringResource(R.string.player_volume),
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
                            imageVector = skinIcon(Icons.Filled.SmartDisplay),
                            contentDescription = stringResource(R.string.player_video),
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
                            skinIcon(Icons.Filled.RepeatOne)
                        } else {
                            skinIcon(Icons.Filled.Repeat)
                        },
                        contentDescription = stringResource(R.string.player_repeat),
                        active = playback.repeatMode != Player.REPEAT_MODE_OFF
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
internal fun PlayerOptionsSheetContent(
    canGoToArtist: Boolean,
    canGoToAlbum: Boolean,
    sleepTimerRemainingMs: Long,
    videoMode: Boolean,
    videoAssigned: Boolean,
    onGoToArtist: () -> Unit,
    onGoToAlbum: () -> Unit,
    onOpenSongInfo: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSelectVideo: () -> Unit,
    onOpenVideoOffset: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        PlayerOptionRow(
            icon = skinIcon(Icons.Filled.Person),
            title = stringResource(R.string.player_go_to_artist),
            enabled = canGoToArtist,
            onClick = onGoToArtist
        )
        Spacer(modifier = Modifier.height(10.dp))
        PlayerOptionRow(
            icon = skinIcon(Icons.Filled.Album),
            title = stringResource(R.string.player_go_to_album),
            enabled = canGoToAlbum,
            onClick = onGoToAlbum
        )
        Spacer(modifier = Modifier.height(10.dp))
        PlayerOptionRow(
            icon = skinIcon(Icons.Filled.Info),
            title = stringResource(R.string.player_song_info),
            onClick = onOpenSongInfo
        )
        Spacer(modifier = Modifier.height(10.dp))
        PlayerOptionRow(
            icon = skinIcon(Icons.Filled.Timer),
            title = if (sleepTimerRemainingMs > 0L) {
                stringResource(
                    R.string.player_sleep_timer_active,
                    formatTime(sleepTimerRemainingMs)
                )
            } else {
                stringResource(R.string.player_sleep_timer)
            },
            onClick = onOpenSleepTimer
        )
        if (videoMode) {
            Spacer(modifier = Modifier.height(10.dp))
            PlayerOptionRow(
                icon = skinIcon(Icons.Filled.SmartDisplay),
                title = stringResource(R.string.player_source),
                onClick = onSelectVideo
            )
            if (videoAssigned) {
                Spacer(modifier = Modifier.height(10.dp))
                PlayerOptionRow(
                    icon = skinIcon(Icons.Filled.GraphicEq),
                    title = stringResource(R.string.player_offset),
                    onClick = onOpenVideoOffset
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun PlayerOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = skinShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(skinSoftFill)
            .border(skinBorderWidth, skinSoftBorder, shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(skinCircleShape())
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) Accent else TextSecondary,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            color = if (enabled) TextPrimary else TextSecondary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = skinIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight),
            contentDescription = null,
            tint = TextSecondary.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SongMetadataContent(
    playback: PlaybackUiState,
    track: AudioTrack?
) {
    val unavailable = stringResource(R.string.info_unavailable)
    val yes = stringResource(R.string.info_yes)
    val no = stringResource(R.string.info_no)

    fun valueOrUnavailable(value: String?): String =
        value?.trim()?.takeIf { it.isNotEmpty() } ?: unavailable

    val songRows = buildList {
        add(stringResource(R.string.info_title) to valueOrUnavailable(track?.title ?: playback.title))
        add(stringResource(R.string.info_artist) to valueOrUnavailable(track?.artist ?: playback.artist))
        add(stringResource(R.string.info_album) to valueOrUnavailable(track?.album ?: playback.album))
        track?.albumArtist?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.info_album_artist) to it)
        }
        track?.genre?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.info_genre) to it)
        }
        track?.year?.let {
            add(stringResource(R.string.info_year) to it.toString())
        }
        track?.trackNumber?.let {
            add(stringResource(R.string.info_track_number) to it.toString())
        }
        track?.discNumber?.let {
            add(stringResource(R.string.info_disc_number) to it.toString())
        }
        track?.composer?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.info_composer) to it)
        }
        track?.isrc?.trim()?.takeIf { it.isNotEmpty() }?.let {
            add(stringResource(R.string.info_isrc) to it)
        }
        add(
            stringResource(R.string.info_duration) to formatTime(
                track?.duration?.takeIf { it > 0L } ?: playback.durationMs
            )
        )
    }

    val fileRows = buildList {
        add(stringResource(R.string.info_format) to valueOrUnavailable(track?.audioFormat))
        add(stringResource(R.string.info_quality) to valueOrUnavailable(track?.audioQuality))
        track?.isDolbyAtmos?.let {
            add(stringResource(R.string.info_dolby_atmos) to if (it) yes else no)
        }
        track?.uri?.let { uri ->
            val fileName = uri.lastPathSegment?.substringAfterLast('/')
                ?.takeIf { it.isNotBlank() }
                ?: uri.toString()
            add(stringResource(R.string.info_file) to fileName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
    ) {
        MetadataSection(
            icon = skinIcon(Icons.Filled.MusicNote),
            title = stringResource(R.string.info_section_song),
            rows = songRows
        )
        MetadataSection(
            icon = skinIcon(Icons.Filled.Storage),
            title = stringResource(R.string.info_section_file),
            rows = fileRows
        )
        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun MetadataSection(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    rows: List<Pair<String, String>>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(skinCircleShape())
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        rows.forEach { (label, value) ->
            Text(
                text = label,
                color = TextSecondary,
                fontSize = 11.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = value,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun SleepTimerDialog(
    remainingMs: Long,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(15, 30, 45, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = skinShape(28.dp),
        title = {
            Text(stringResource(R.string.sleep_timer_title))
        },
        text = {
            Column {
                Text(
                    text = if (remainingMs > 0L) {
                        stringResource(
                            R.string.sleep_timer_remaining,
                            formatTime(remainingMs)
                        )
                    } else {
                        stringResource(R.string.sleep_timer_description)
                    },
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                presets.forEach { minutes ->
                    Text(
                        text = stringResource(
                            R.string.sleep_timer_minutes,
                            minutes
                        ),
                        color = Color.White,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(minutes) }
                            .padding(vertical = 14.dp)
                    )
                }

                if (remainingMs > 0L) {
                    Text(
                        text = stringResource(R.string.sleep_timer_turn_off),
                        color = Accent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(0) }
                            .padding(vertical = 14.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
        containerColor = Color(0xFF1B1720)
    )
}
