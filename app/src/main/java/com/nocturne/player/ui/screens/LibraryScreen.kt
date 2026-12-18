package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.ui.components.SongItem
import com.nocturne.player.data.FavoriteEntity
import com.nocturne.player.ui.theme.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.size
import com.nocturne.player.ui.components.liquidGlassSurface
import java.text.Normalizer
import java.util.Locale

@Composable
fun LibraryScreen(
    tracks: List<AudioTrack>,
    artists: List<ArtistInfo>,
    albums: List<AlbumInfo>,
    favoriteTracks: List<FavoriteEntity>,
    onTrackFavoriteClick: (AudioTrack) -> Unit,
    onTrackClick: (List<AudioTrack>, Int) -> Unit,
    onShuffleClick: (List<AudioTrack>) -> Unit,
    fabBottomOffset: androidx.compose.ui.unit.Dp,
    isLoading: Boolean,
    hasPermission: Boolean,
    searchText: String,
    onSearchTextChange: (String) -> Unit,
    selectedLibrarySection: Int,
    onLibrarySectionChange: (Int) -> Unit,
    onArtistClick: (ArtistInfo) -> Unit,
    onAlbumClick: (AlbumInfo) -> Unit,
    onRequestPermission: () -> Unit,
    onRefreshLibrary: () -> Unit,
    listState: LazyListState,
    modifier: Modifier = Modifier
) {

    val normalizedSearch = searchText.trim()

    val favoriteTrackIds = remember(favoriteTracks) {
        favoriteTracks.mapTo(HashSet()) { it.itemId }
    }

    val searchTokens = remember(normalizedSearch) {
        normalizedSearch
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .map(::normalizeForSearch)
    }

    var favoritesOnly by remember { mutableStateOf(false) }

    val libraryTracks = remember(
        tracks,
        searchTokens,
        selectedLibrarySection,
        favoritesOnly,
        favoriteTrackIds
    ) {
        if (selectedLibrarySection == 0) {
            tracks.filter { track ->
                val matchesFavorite = !favoritesOnly ||
                    track.id.toString() in favoriteTrackIds

                matchesFavorite && matchesSearchTokens(
                    tokens = searchTokens,
                    fields = listOf(
                        track.title,
                        track.artist,
                        track.album,
                        track.albumArtist.orEmpty(),
                        track.audioFormat.orEmpty(),
                        track.audioQuality.orEmpty(),
                        track.year?.toString().orEmpty()
                    )
                )
            }
        } else {
            emptyList()
        }
    }

    val libraryArtists = remember(
        artists,
        searchTokens,
        selectedLibrarySection
    ) {
        if (selectedLibrarySection == 1) {
            artists.filter {
                matchesSearchTokens(
                    tokens = searchTokens,
                    fields = listOf(it.name)
                )
            }
        } else {
            emptyList()
        }
    }

    val libraryAlbums = remember(
        albums,
        searchTokens,
        selectedLibrarySection
    ) {
        if (selectedLibrarySection == 2) {
            albums.filter {
                matchesSearchTokens(
                    tokens = searchTokens,
                    fields = listOf(
                        it.title,
                        it.artist,
                        it.year?.toString().orEmpty()
                    )
                )
            }
        } else {
            emptyList()
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
            contentPadding = PaddingValues(
                top = 28.dp,
                bottom = 28.dp
            )
        ) {

        item {
            Text(
                text = stringResource(R.string.library_title),
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.library_heading),
                color = TextPrimary,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.library_track_count, tracks.size),
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                IconButton(
                    onClick = onRefreshLibrary,
                    enabled = !isLoading && hasPermission
                ) {
                    Icon(
                        imageVector = skinIcon(Icons.Filled.Refresh),
                        contentDescription = stringResource(R.string.library_refresh),
                        tint = if (!isLoading && hasPermission) {
                            Accent
                        } else {
                            TextSecondary
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            OutlinedTextField(
                value = searchText,
                onValueChange = onSearchTextChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        stringResource(R.string.library_search_hint),
                        color = TextSecondary
                    )
                },
                singleLine = true,
                shape = skinShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Accent,
                    unfocusedBorderColor = SurfaceDark,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = Accent
                )
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    stringResource(R.string.library_tab_songs),
                    stringResource(R.string.library_tab_artists),
                    stringResource(R.string.library_tab_albums)
                ).forEachIndexed { index, section ->

                    TextButton(
                        onClick = {
                            onLibrarySectionChange(index)
                        },
                        shape = if (isPixelSkin) skinShape(12.dp) else ButtonDefaults.textShape,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = section,
                            color = if (
                                selectedLibrarySection == index
                            ) Accent else TextSecondary
                        )
                    }
                }
            }

            if (selectedLibrarySection == 0) {
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterPill(
                        label = stringResource(R.string.library_filter_all),
                        selected = !favoritesOnly,
                        onClick = { favoritesOnly = false }
                    )

                    FilterPill(
                        label = stringResource(R.string.library_filter_favorites),
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = true }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = when (selectedLibrarySection) {
                    0 -> stringResource(R.string.library_all_songs)
                    1 -> stringResource(R.string.library_all_artists)
                    else -> stringResource(R.string.library_all_albums)
                },
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(14.dp))
        }

        when {
            !hasPermission -> {
                item {
                    Text(
                        text = stringResource(R.string.library_permission_needed),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = onRequestPermission
                    ) {
                        Text(stringResource(R.string.library_grant_permission))
                    }
                }
            }

            isLoading -> {
                item {
                    CircularProgressIndicator(
                        color = Accent
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = stringResource(R.string.library_scanning),
                        color = TextSecondary
                    )
                }
            }

            tracks.isEmpty() -> {
                item {
                    Text(
                        text = stringResource(R.string.library_no_songs),
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            else -> {
                when (selectedLibrarySection) {

                    0 -> {
                        item {
                            Text(
                                text = stringResource(R.string.library_song_count, libraryTracks.size),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (libraryTracks.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.library_no_matches),
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = libraryTracks,
                                key = { _, track -> track.id }
                            ) { index, track ->
                                SongItem(
                                    title = track.title,
                                    artist = track.artist,
                                    symbol = "♫",
                                    artworkUri = track.uri,
                                    onClick = {
                                        onTrackClick(
                                            libraryTracks,
                                            index
                                        )
                                    },
                                    format = track.audioFormat,
                                    isFavorite = track.id.toString() in favoriteTrackIds,
                                    onFavoriteClick = {
                                        onTrackFavoriteClick(track)
                                    }
                                )
                            }
                        }
                    }

                    1 -> {
                        item {
                            Text(
                                text = stringResource(R.string.library_artist_count, libraryArtists.size),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (libraryArtists.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.library_no_artists),
                                    color = TextSecondary
                                )
                            }
                        } else {
                            items(
                                items = libraryArtists,
                                key = { it.name }
                            ) { artist ->
                                SongItem(
                                    title = artist.name,
                                    artist = stringResource(
                                        R.string.library_artist_stats,
                                        artist.trackCount,
                                        artist.albumCount
                                    ),
                                    symbol = "♫",
                                    onClick = {
                                        onArtistClick(artist)
                                    }
                                )
                            }
                        }
                    }

                    2 -> {
                        item {
                            Text(
                                text = stringResource(R.string.library_album_count, libraryAlbums.size),
                                color = TextSecondary,
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (libraryAlbums.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.library_no_albums),
                                    color = TextSecondary
                                )
                            }
                        } else {
                            items(
                                items = libraryAlbums,
                                key = { "${it.artist}::${it.title}" }
                            ) { album ->
                                val albumSubtitle = buildString {
                                    append(album.artist)

                                    album.year?.let {
                                        append(" · ")
                                        append(it)
                                    }

                                    append(" · ")
                                    append(
                                        stringResource(
                                            R.string.library_song_count,
                                            album.trackCount
                                        )
                                    )
                                }

                                SongItem(
                                    title = album.title,
                                    artist = albumSubtitle,
                                    symbol = "▣",
                                    artworkUri = album.tracks.firstOrNull()?.uri,
                                    onClick = {
                                        onAlbumClick(album)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

        if (selectedLibrarySection == 0 && libraryTracks.isNotEmpty()) {
            FloatingActionButton(
                onClick = {
                    onShuffleClick(libraryTracks)
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 24.dp,
                        bottom = fabBottomOffset + 24.dp
                    )
                    .size(58.dp),
                shape = skinCircleShape(),
                containerColor = Color.Transparent,
                contentColor = TextPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp,
                    focusedElevation = 0.dp,
                    hoveredElevation = 0.dp
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .liquidGlassSurface(skinCircleShape())
                        .skinPanel(skinCircleShape()),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = skinIcon(Icons.Filled.Shuffle),
                        contentDescription = stringResource(R.string.library_play_random),
                        tint = TextPrimary,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
        }
    }
}

private fun normalizeForSearch(value: String): String {
    val decomposed = Normalizer.normalize(value, Normalizer.Form.NFD)
    return decomposed
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
}

private fun matchesSearchTokens(
    tokens: List<String>,
    fields: List<String>
): Boolean {
    if (tokens.isEmpty()) return true

    val haystack = fields.joinToString(" ") { normalizeForSearch(it) }
    return tokens.all { token -> haystack.contains(token) }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(skinShape(12.dp))
            .background(if (selected) Accent else SurfaceDark)
            .skinPanel(skinShape(12.dp))
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick
            )
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}