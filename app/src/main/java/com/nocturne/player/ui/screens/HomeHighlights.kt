package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.theme.SurfaceDark
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.skinCircleShape
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape

@Composable
internal fun HomeAlbumsSection(
    albums: List<AlbumInfo>,
    onAlbumClick: (AlbumInfo) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.home_albums),
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (albums.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(134.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_no_albums),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.height(134.dp),
                contentPadding = PaddingValues(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = albums.take(5),
                    key = { album -> "${album.artist}:${album.title}" }
                ) { album ->
                    Column(
                        modifier = Modifier
                            .width(112.dp)
                            .clickable { onAlbumClick(album) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .clip(skinShape(12.dp))
                                .background(SurfaceDark)
                                .skinPanel(skinShape(12.dp))
                        ) {
                            AlbumArt(
                                artworkUri = album.tracks.firstOrNull()?.uri,
                                modifier = Modifier.fillMaxSize(),
                               sizePx = 448,
                                fullQuality = true
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = album.title,
                            modifier = Modifier.fillMaxWidth(),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(34.dp))
    }
}

@Composable
internal fun HomeArtistsSection(
    artists: List<ArtistInfo>,
    onArtistClick: (ArtistInfo) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.home_artists),
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (artists.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_no_artists),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.height(106.dp),
                contentPadding = PaddingValues(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = artists.take(5),
                    key = { artist -> artist.name }
                ) { artist ->
                    Column(
                        modifier = Modifier
                            .width(92.dp)
                            .clickable { onArtistClick(artist) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(skinCircleShape())
                                .background(SurfaceDark)
                                .skinPanel(skinCircleShape()),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = skinIcon(Icons.Filled.Person),
                                contentDescription = null,
                                tint = TextSecondary,
                                modifier = Modifier.size(42.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = artist.name,
                            modifier = Modifier.fillMaxWidth(),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(34.dp))
    }
}
