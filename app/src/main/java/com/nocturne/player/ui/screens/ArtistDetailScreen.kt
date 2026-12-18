package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import com.nocturne.player.R
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.data.LibraryOrganizer
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.components.SongItem
import com.nocturne.player.ui.theme.*

@Composable
fun ArtistDetailScreen(
    artist: ArtistInfo,
    tracks: List<AudioTrack>,
    listState: LazyListState,
    albums: List<AlbumInfo>,
    onBack: () -> Unit,
    onViewMore: () -> Unit,
    onTrackClick: (List<AudioTrack>, Int) -> Unit,
    isTrackFavorite: (AudioTrack) -> Boolean,
    onTrackFavoriteClick: (AudioTrack) -> Unit,
    onAlbumClick: (AlbumInfo) -> Unit,
    modifier: Modifier = Modifier
) {

    val artistTracks = remember(tracks, artist) {
        tracks.filter {
            LibraryOrganizer.getMainArtist(it)
                .equals(artist.name, ignoreCase = true)
        }
    }

   val artistAlbums = remember(albums, artist) {
       artist.albums.mapNotNull { albumTitle ->
           albums.firstOrNull { album ->
               album.title.equals(albumTitle, ignoreCase = true) &&
                   album.artist.equals(artist.name, ignoreCase = true)
           }
       }
   }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {

        item {


            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to SurfaceDark,
                                0.45f to SurfaceDark,
                                1.0f to Background
                            )
                        )
                    )
            ) {

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Icon(
                        imageVector = skinIcon(Icons.AutoMirrored.Filled.ArrowBack),
                        contentDescription = stringResource(R.string.action_back),
                        tint = TextPrimary
                    )
                }
            }


                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-30).dp)
                        .padding(horizontal = if (isPixelSkin) 22.dp else 0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Box(
                        modifier = Modifier
                            .size(78.dp)
                            .clip(skinCircleShape())
                            .background(Accent)
                            .skinPanel(skinCircleShape()),
                        contentAlignment = Alignment.Center
                    ) {

                        Text(
                            text = artist.name
                                .firstOrNull()
                                ?.uppercase() ?: "?",
                            color = Background,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = artist.name,
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = if (isPixelSkin) TextAlign.Center else null
                    )

                    Spacer(modifier = Modifier.height(8.dp))


                    Text(
                        text = stringResource(R.string.artist_info_soon),
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = if (isPixelSkin) TextAlign.Center else null
                    )

                    Spacer(modifier = Modifier.height(8.dp))


                    Text(
                        text = stringResource(
                            R.string.library_artist_stats,
                            artist.trackCount,
                            artist.albumCount
                        ),
                        color = TextSecondary,
                        fontSize = 12.sp,
                        textAlign = if (isPixelSkin) TextAlign.Center else null
                    )
                }

                Spacer(modifier = Modifier.height((-10).dp))

                Column(
                    modifier = Modifier.padding(horizontal = 22.dp)
                ) {

                Text(
                    text = stringResource(R.string.songs_upper),
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (artistTracks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_songs_available),
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                   artistTracks.take(10).forEachIndexed { index, track ->
                        SongItem(
                            title = track.title,
                            artist = track.artist,
                           symbol = track.title.take(1).uppercase().ifBlank { "♪" },
                           artworkUri = track.uri,
                           onClick = { onTrackClick(artistTracks, index) },
                           format = track.audioFormat,
                           isFavorite = isTrackFavorite(track),
                           onFavoriteClick = { onTrackFavoriteClick(track) }
                        )
                    }
                }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (artistTracks.size > 10) {

                        TextButton(
                            onClick = onViewMore,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.action_view_more),
                                color = Accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))


                Text(
                    text = stringResource(R.string.albums_upper),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

               if (artistAlbums.isEmpty()) {

                    Text(
                        text = stringResource(R.string.artist_no_albums),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )

                } else {

                   LazyRow(
                       horizontalArrangement = Arrangement.spacedBy(14.dp),
                       contentPadding = PaddingValues(end = 8.dp)
                   ) {
                       items(
                           items = artistAlbums,
                           key = { album -> "${album.artist}:${album.title}" }
                       ) { album ->
                           Column(
                               modifier = Modifier
                                   .width(132.dp)
                                   .clickable { onAlbumClick(album) },
                               horizontalAlignment = Alignment.CenterHorizontally
                           ) {
                               Box(
                                   modifier = Modifier
                                       .fillMaxWidth()
                                       .aspectRatio(1f)
                                       .clip(skinShape(16.dp))
                                       .background(SurfaceDark)
                                       .skinPanel(skinShape(16.dp))
                               ) {
                                   AlbumArt(
                                       artworkUri = album.tracks.firstOrNull()?.uri,
                                       modifier = Modifier.fillMaxSize(),
                                       placeholder = {
                                           Text(
                                               text = album.title.firstOrNull()?.uppercase() ?: "?",
                                               color = Accent,
                                               fontSize = 32.sp,
                                               fontWeight = FontWeight.Bold
                                           )
                                       }
                                   )
                               }

                               Spacer(modifier = Modifier.height(8.dp))
                               AlbumTitleMarquee(
                                   title = album.title,
                                   modifier = Modifier.fillMaxWidth()
                               )
                           }
                       }
                   }
                }


                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.artist_featured_in),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (artist.featuredAlbums.isEmpty()) {

                    Text(
                        text = stringResource(R.string.artist_no_collaborations),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )

                } else {

                    artist.featuredAlbums.forEach { album ->

                        Column(
                            modifier = Modifier.padding(
                                vertical = 10.dp
                            )
                        ) {

                            Text(
                                text = album.title,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium
                            )

                            Text(
                                text = album.artist,
                                color = TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
