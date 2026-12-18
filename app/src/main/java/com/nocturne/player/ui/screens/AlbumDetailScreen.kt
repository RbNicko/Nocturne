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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.data.MotionArtworkEntity
import com.nocturne.player.ui.theme.*
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.components.MotionArtworkGif
import com.nocturne.player.ui.components.MotionArtworkVideo
import com.nocturne.player.ui.components.StarfieldBackground
import androidx.compose.runtime.key
import java.io.File
import com.nocturne.player.ui.components.SongItem
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete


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
    motionArtworkItems: List<MotionArtworkEntity>,
    isMotionArtworkLoading: Boolean,
    motionArtworkImportError: String?,
    onImportMotionArtwork: () -> Unit,
    onSetPrimaryMotionArtwork: (Long) -> Unit,
    onDeleteMotionArtwork: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val artworkUri = album.tracks.firstOrNull()?.uri

    val albumMotionArtwork = remember(motionArtworkItems) {
        val candidate = motionArtworkItems.firstOrNull { it.isPrimary }
            ?: motionArtworkItems.firstOrNull()

        candidate?.takeIf { artwork ->
            (artwork.format == "GIF" || artwork.format == "VIDEO") &&
                File(artwork.filePath).let { it.exists() && it.length() > 0L }
        }
    }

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

            Column(
                modifier = Modifier.fillMaxWidth()
            ) {

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(450.dp)
                ) {

                AlbumArt(
                    artworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 1600,
                    fullQuality = true
                )

                albumMotionArtwork?.let { artwork ->
                    key(artwork.id) {
                        when (artwork.format) {
                            "GIF" -> MotionArtworkGif(
                                filePath = artwork.filePath,
                                modifier = Modifier.fillMaxSize()
                            )

                            "VIDEO" -> MotionArtworkVideo(
                                filePath = artwork.filePath,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(y = 5.dp)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0xFF111111).copy(alpha = 0.0f),
                                    0.40f to Color(0xFF111111).copy(alpha = 0.05f),
                                    0.60f to Color.Black.copy(alpha = 0.18f),
                                    0.75f to Color.Black.copy(alpha = 0.48f),
                                    0.90f to Color.Black.copy(alpha = 0.82f),
                                    1.0f to Color.Black
                                )
                            )
                        )
                )

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 36.dp)
                ) {
                    Icon(
                        imageVector = skinIcon(Icons.AutoMirrored.Filled.ArrowBack),
                        contentDescription = stringResource(R.string.action_back),
                        tint = TextPrimary
                    )
                }


                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(start = 12.dp, top = 36.dp)
                ) {
                    IconButton(
                        onClick = { showTextColorMenu = true }
                    ) {
                        Icon(
                            imageVector = skinIcon(Icons.Filled.MoreVert),
                            contentDescription = stringResource(R.string.album_color_options),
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
                                    Text(stringResource(R.string.album_white_text))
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
                                    Text(stringResource(R.string.album_black_text))
                                }
                            },
                            onClick = {
                                useDarkAlbumText = true
                                showTextColorMenu = false
                            }
                        )
                    }
                }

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
                            value = album.audioQuality(context),
                            color = albumTextColor,
                        )

                        AlbumMetadataItem(
                            value = album.audioFormat(context),
                            color = albumTextColor,
                        )
                    }
                }
            }

    Spacer(modifier = Modifier.height(3.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .offset(y = (-40).dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {


        FilledIconButton(
            onClick = onShuffle,
            modifier = Modifier.size(48.dp),
            shape = skinCircleShape(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = SurfaceDark,
                contentColor = TextPrimary
            )
        ) {
            Icon(
                imageVector = skinIcon(Icons.Filled.Shuffle),
                contentDescription = stringResource(R.string.album_shuffle),
                modifier = Modifier.size(23.dp)
            )
        }

        Spacer(modifier = Modifier.width(28.dp))


        FilledIconButton(
            onClick = onPlay,
            modifier = Modifier.size(60.dp),
            shape = skinCircleShape(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = TextPrimary,
                contentColor = Background
            )
        ) {
            Icon(
                imageVector = skinIcon(Icons.Filled.PlayArrow),
                contentDescription = stringResource(R.string.album_play),
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.width(28.dp))


        FilledIconButton(
            onClick = onFavorite,
            modifier = Modifier.size(48.dp),
            shape = skinCircleShape(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = SurfaceDark,
                contentColor = TextPrimary
            )
        ) {
            Icon(
                imageVector = if (isFavorite) {
                    skinIcon(Icons.Filled.Favorite)
                } else {
                    skinIcon(Icons.Filled.FavoriteBorder)
                },
                contentDescription = stringResource(R.string.album_favorite),
                modifier = Modifier.size(23.dp)
            )
        }
    }
        Spacer(modifier = Modifier.height(28.dp))


                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.songs_upper),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = stringResource(R.string.organize_upper),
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
                   Spacer(modifier = Modifier.height(28.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.album_motion_artwork),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (isMotionArtworkLoading) {
                                stringResource(R.string.album_motion_loading)
                            } else {
                                stringResource(
                                    R.string.album_motion_available,
                                    motionArtworkItems.size
                                )
                            },
                            color = TextSecondary,
                            fontSize = 12.sp
                        )

                        motionArtworkImportError?.let { error ->
                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = error,
                                color = Color(0xFFFF6B6B),
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedButton(
                            onClick = onImportMotionArtwork,
                            modifier = Modifier.fillMaxWidth(),
                            shape = if (isPixelSkin) skinShape(12.dp) else ButtonDefaults.outlinedShape,
                            enabled = !isMotionArtworkLoading
                        ) {
                            Icon(
                                imageVector = skinIcon(Icons.Filled.Add),
                                contentDescription = null
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(stringResource(R.string.album_import_animation))
                        }
                        Spacer(modifier = Modifier.height(16.dp))

                        if (motionArtworkItems.isEmpty()) {
                            Text(
                                text = stringResource(R.string.album_no_animations),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            motionArtworkItems.forEach { artwork ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = artwork.format,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )

                                        Text(
                                            text = "${artwork.fileSize / 1024} KB",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    if (artwork.isPrimary) {
                                        Text(
                                            text = stringResource(R.string.album_primary),
                                            color = TextPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    } else {
                                        TextButton(
                                            onClick = {
                                                onSetPrimaryMotionArtwork(artwork.id)
                                            }
                                        ) {
                                            Text(
                                                text = stringResource(R.string.album_make_primary),
                                                color = TextPrimary,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            onDeleteMotionArtwork(artwork.id)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = skinIcon(Icons.Filled.Delete),
                                            contentDescription = stringResource(R.string.album_delete_animation),
                                            tint = TextSecondary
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
