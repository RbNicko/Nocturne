package com.nocturne.player.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.data.LibraryOrganizer
import com.nocturne.player.ui.components.SongItem
import com.nocturne.player.ui.theme.*

private enum class SongSortMode {
    ALPHABETICAL,
    LOCAL_TOP,
    WORLDWIDE_TOP
}

@Composable
fun ArtistSongsScreen(
    artist: ArtistInfo,
    tracks: List<AudioTrack>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {

    val artistTracks = remember(tracks, artist) {
        tracks.filter {
            LibraryOrganizer.getMainArtist(it)
                .equals(artist.name, ignoreCase = true)
        }
    }

    var sortMode by remember {
        mutableStateOf(SongSortMode.ALPHABETICAL)
    }

    var sortMenuExpanded by remember {
    mutableStateOf(false)
    }

    val sortedTracks = remember(artistTracks, sortMode) {
        when (sortMode) {
            SongSortMode.ALPHABETICAL ->
                artistTracks.sortedBy { it.title.lowercase() }

            SongSortMode.LOCAL_TOP ->
                artistTracks

            SongSortMode.WORLDWIDE_TOP ->
                artistTracks
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {


        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            IconButton(onClick = onBack) {
                Icon(
                    imageVector = skinIcon(Icons.AutoMirrored.Filled.ArrowBack),
                    contentDescription = stringResource(R.string.action_back),
                    tint = TextPrimary
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = stringResource(R.string.songs_upper),
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }


        Text(
            text = artist.name,
            color = TextSecondary,
            fontSize = 13.sp,
            modifier = Modifier.padding(
                start = 22.dp,
                end = 22.dp,
                bottom = 18.dp
            )
        )



            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Text(
                    text = stringResource(R.string.organize_upper),
                    color = TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )

                Box {

                    TextButton(
                        onClick = {
                            sortMenuExpanded = true
                        }
                    ) {
                        Text(
                            text = when (sortMode) {
                                SongSortMode.ALPHABETICAL -> stringResource(R.string.sort_alphabetical)
                                SongSortMode.LOCAL_TOP -> stringResource(R.string.sort_local_top)
                                SongSortMode.WORLDWIDE_TOP -> stringResource(R.string.sort_worldwide_top)
                            },
                            color = TextPrimary,
                            fontSize = 12.sp
                        )

                        Icon(
                            imageVector = skinIcon(Icons.Default.KeyboardArrowDown),
                            contentDescription = stringResource(R.string.organize_change),
                            tint = TextSecondary
                        )
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = {
                            sortMenuExpanded = false
                        }
                    ) {

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_alphabetical)) },
                            onClick = {
                                sortMode = SongSortMode.ALPHABETICAL
                                sortMenuExpanded = false
                            }
                        )

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_local_top)) },
                            onClick = {
                                sortMode = SongSortMode.LOCAL_TOP
                                sortMenuExpanded = false
                            }
                        )

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.sort_worldwide_top)) },
                            onClick = {
                                sortMode = SongSortMode.WORLDWIDE_TOP
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }


        Spacer(modifier = Modifier.height(16.dp))


        if (artistTracks.isEmpty()) {

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.no_songs_available),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
            }

        } else {

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 22.dp,
                    end = 22.dp,
                    bottom = 32.dp
                )
            ) {

                items(
                    items = sortedTracks,
                    key = { it.id }
                ) { track ->

                    SongItem(
                        title = track.title,
                        artist = track.artist,
                        symbol = "♫",
                        format = track.audioFormat
                    )
                }
            }
        }
    }
    }