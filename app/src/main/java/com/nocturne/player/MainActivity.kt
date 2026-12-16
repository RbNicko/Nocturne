package com.nocturne.player

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.AudioQualityReader
import com.nocturne.player.ui.components.NavCapsule
import com.nocturne.player.ui.components.rememberCapsuleScrollState
import com.nocturne.player.ui.screens.AlbumDetailScreen
import com.nocturne.player.ui.screens.ExcludedFoldersScreen
import com.nocturne.player.ui.screens.ArtistDetailScreen
import com.nocturne.player.ui.screens.ArtistSongsScreen
import com.nocturne.player.ui.screens.HomeScreen
import com.nocturne.player.ui.screens.LibraryScreen
import com.nocturne.player.ui.screens.PlayerScreen
import com.nocturne.player.ui.screens.SettingsScreen
import com.nocturne.player.ui.theme.*
import androidx.compose.ui.platform.LocalDensity

class MainActivity : ComponentActivity() {

    private val viewModel: NocturneViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.dark(
                android.graphics.Color.TRANSPARENT
            )
        )

        setContent {
            NocturneApp(viewModel)
        }
    }
}


@Composable
fun NocturneApp(vm: NocturneViewModel) {

    val libraryListState = rememberLazyListState()
    val artistDetailListState = rememberLazyListState()

    val capsuleState = rememberCapsuleScrollState()

    val favoriteTracks by vm.favoriteTracks.collectAsState()
    val recentTracks by vm.recentTracks.collectAsState()
    val favoriteAlbums by vm.favoriteAlbums.collectAsState()
    val homeAlbumHighlights = remember(vm.albums) {
        vm.albums.shuffled().take(5)
    }
    val homeArtistHighlights = remember(vm.artists) {
        vm.artists.shuffled().take(5)
    }
    val playback by vm.playbackState.collectAsState()
    val queue by vm.queue.collectAsState()
    val videoState by vm.videoPlaybackState.collectAsState()

    val selectedArtist = vm.selectedArtist
    val selectedAlbum = vm.selectedAlbum

    val currentTrack = remember(playback.mediaId, vm.tracks) {
        vm.tracks.firstOrNull { it.id.toString() == playback.mediaId }
    }

    val context = LocalContext.current

    val qualityInfo by produceState<AudioQualityInfo?>(
        initialValue = null,
        currentTrack?.id
    ) {
        value = null

        value = currentTrack?.let {
            AudioQualityReader.read(context.applicationContext, it)
        }
    }

    val fallbackQualityLabel = currentTrack
        ?.let { listOfNotNull(it.audioQuality, it.audioFormat) }
        ?.joinToString(" • ")
        ?.takeIf { it.isNotBlank() }

    val qualityLabel = qualityInfo?.shortLabel(context) ?: fallbackQualityLabel

    val currentIsFavorite = favoriteTracks.any {
        it.itemId == playback.mediaId
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->
            vm.onPermissionResult(granted)
        }

    val motionArtworkPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val album = vm.selectedAlbum ?: return@rememberLauncherForActivityResult

        val artworks = uris.mapNotNull { uri ->
            val mimeType = context.contentResolver.getType(uri)

            val format = when (mimeType) {
                "image/gif" -> "GIF"
                "video/mp4", "video/webm" -> "VIDEO"
                else -> null
            }

            format?.let { uri to it }
        }

        vm.importMotionArtworks(
            artworks = artworks,
            album = album
        )
    }

    val appContext = LocalContext.current.applicationContext
    val videoPreferences = remember {
        appContext.getSharedPreferences("nocturne_video_sources", android.content.Context.MODE_PRIVATE)
    }
    var pendingVideoTrackId by remember { mutableStateOf<String?>(null) }
    var videoMode by remember(playback.mediaId) { mutableStateOf(false) }
    var selectedVideoUri by remember(playback.mediaId) {
        mutableStateOf(
            playback.mediaId
                ?.takeIf { it.isNotBlank() }
                ?.let { videoPreferences.getString("video_source_$it", null) }
                ?.let(Uri::parse)
        )
    }
    var selectedVideoOffsetMs by remember(playback.mediaId) {
        mutableStateOf(
            playback.mediaId
                ?.takeIf { it.isNotBlank() }
                ?.let { videoPreferences.getLong("video_offset_$it", 0L) }
                ?: 0L
        )
    }
    val videoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val trackId = pendingVideoTrackId
        if (uri != null && trackId != null) {
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            videoPreferences.edit()
                .putString("video_source_$trackId", uri.toString())
                .apply()
            if (trackId == playback.mediaId) {
                selectedVideoUri = uri
                videoMode = true
            }
        }
        pendingVideoTrackId = null
    }

    val selectVideoSource = {
        pendingVideoTrackId = playback.mediaId
        videoPickerLauncher.launch(arrayOf("video/*"))
    }

    LaunchedEffect(playback.mediaId, selectedVideoUri) {
        if (selectedVideoUri != null) {
            vm.loadVideo(
                uri = selectedVideoUri!!,
                startPositionMs = 0L,
                playWhenReady = videoMode && playback.isPlaying
            )
        } else {
            vm.clearVideo()
        }
    }

    LaunchedEffect(
        videoMode,
        playback.isPlaying,
        selectedVideoUri,
        selectedVideoOffsetMs
    ) {
        if (selectedVideoUri == null || !videoMode) {
            vm.pauseVideo()
        } else if (playback.isPlaying) {
            vm.resumeVideoSynchronized(selectedVideoOffsetMs)
        } else {
            vm.pauseVideo()
        }
    }

    LaunchedEffect(
    videoMode,
    selectedVideoUri,
    selectedVideoOffsetMs,
    playback.mediaId
    ) {
    if (videoMode && selectedVideoUri != null) {
        while (true) {
            val audioPosition = vm.positionMs

            val targetVideoPosition = (
                audioPosition - selectedVideoOffsetMs
            ).coerceAtLeast(0L)

            vm.synchronizeVideoTo(
                targetPositionMs = targetVideoPosition,
                toleranceMs = 1000L
            )

            kotlinx.coroutines.delay(500L)
        }
    }
}

    BackHandler(enabled = vm.canGoBack) {
        vm.goBack()
    }

    LaunchedEffect(
        vm.selectedTab,
        selectedArtist,
        selectedAlbum,
        vm.showArtistSongs,
        vm.showExcludedFolders,
        vm.showPlayer
    ) {
        capsuleState.show()
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Background,
            surface = SurfaceDark,
            primary = Accent,
            onBackground = TextPrimary,
            onSurface = TextPrimary
        )
    ) {

        Scaffold(
            containerColor = Background
        ) { padding ->

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(capsuleState.connection)
            ) {


                if (selectedAlbum != null) {

                    AlbumDetailScreen(
                        album = selectedAlbum,
                        onBack = { vm.closeAlbum() },
                        onShuffle = { vm.playSelectedAlbum(shuffle = true) },
                        onPlay = { vm.playSelectedAlbum(shuffle = false) },
                        onFavorite = { vm.toggleAlbumFavorite(selectedAlbum) },
                        isFavorite = favoriteAlbums.any {
                            it.itemId == vm.albumFavoriteId(selectedAlbum)
                        },
                        onPlayTrack = { index ->
                            vm.playTracks(selectedAlbum.tracks, index)
                        },
                        isTrackFavorite = { track ->
                            favoriteTracks.any { it.itemId == track.id.toString() }
                        },
                        onTrackFavorite = { track ->
                            vm.toggleTrackFavorite(track)
                        },
                        motionArtworkItems = vm.motionArtworkItems,
                        isMotionArtworkLoading = vm.isMotionArtworkLoading,
                        motionArtworkImportError = vm.motionArtworkImportError,
                        onImportMotionArtwork = {
                            motionArtworkPickerLauncher.launch(
                                arrayOf("image/gif", "video/mp4", "video/webm")
                            )
                        },
                        onSetPrimaryMotionArtwork = { id ->
                            vm.setPrimaryMotionArtwork(id, selectedAlbum)
                        },
                        onDeleteMotionArtwork = { id ->
                            vm.deleteMotionArtwork(id, selectedAlbum)
                        },
                        modifier = Modifier
                    )

                } else if (selectedArtist != null && vm.showArtistSongs) {

                    ArtistSongsScreen(
                        artist = selectedArtist,
                        tracks = vm.tracks,
                        onBack = { vm.closeArtistSongs() },
                        modifier = Modifier.padding(padding)
                    )

                } else if (selectedArtist != null) {

                    ArtistDetailScreen(
                        artist = selectedArtist,
                        tracks = vm.tracks,
                        listState = artistDetailListState,
                        albums = vm.albums,
                        onBack = { vm.closeArtist() },
                        onViewMore = { vm.openArtistSongs() },
                        onTrackClick = { list, index ->
                            vm.playTracks(list, index)
                        },
                        isTrackFavorite = { track ->
                            favoriteTracks.any { it.itemId == track.id.toString() }
                        },
                        onTrackFavoriteClick = { track ->
                            vm.toggleTrackFavorite(track)
                        },
                        onAlbumClick = { album -> vm.openAlbum(album) },
                        modifier = Modifier.padding(padding)
                    )

                } else {

                    when (vm.selectedTab) {

                        0 -> HomeScreen(
                            topTracks = vm.topTracks,
                            recentTracks = recentTracks,
                            onRecentTrackClick = { list, index ->
                                vm.playTracks(list, index)
                            },
                            albums = homeAlbumHighlights,
                            artists = homeArtistHighlights,
                            onAlbumClick = { vm.openAlbum(it) },
                            onArtistClick = { vm.openArtist(it) },
                            selectedTopPeriod = vm.selectedTopPeriod,
                            onTopPeriodChange = { vm.selectTopPeriod(it) },
                            isTopLoading = vm.isTopLoading,
                            selectedPlaybackPeriod = vm.selectedPlaybackPeriod,
                            playbackTimeDistribution = vm.playbackTimeDistribution,
                            onPlaybackPeriodChange = { vm.selectPlaybackPeriod(it) },
                            modifier = Modifier.padding(padding)
                        )

                        1 -> LibraryScreen(
                            tracks = vm.tracks,
                            listState = libraryListState,
                            artists = vm.artists,
                            albums = vm.albums,
                            favoriteTracks = favoriteTracks,
                            onTrackFavoriteClick = { track ->
                                vm.toggleTrackFavorite(track)
                            },
                            onTrackClick = { list, index ->
                                vm.playTracks(list, index)
                            },
                            onShuffleClick = { list ->
                                vm.playTracks(
                                    tracks = list,
                                    startIndex = list.indices.random(),
                                    shuffle = true
                                )
                            },
                            fabBottomOffset = with(LocalDensity.current) {
                                (capsuleState.heightPx - capsuleState.hiddenPx).toDp()
                            },
                            onArtistClick = { artist ->
                                vm.openArtist(artist)
                            },
                            onAlbumClick = { album ->
                                vm.openAlbum(album)
                            },
                            isLoading = vm.isLoading,
                            hasPermission = vm.hasPermission,
                            searchText = vm.searchText,
                            onSearchTextChange = { vm.updateSearchText(it) },
                            selectedLibrarySection = vm.selectedLibrarySection,
                            onLibrarySectionChange = {
                                vm.selectLibrarySection(it)
                            },
                            onRequestPermission = {
                                permissionLauncher.launch(vm.audioPermission)
                            },
                            onRefreshLibrary = { vm.refreshLibrary() },
                            modifier = Modifier.padding(padding)
                        )


                        2 -> if (vm.showExcludedFolders) {

                            ExcludedFoldersScreen(
                                folders = vm.excludedFolders.sorted(),
                                onBack = { vm.closeExcludedFolders() },
                                onFolderPicked = { uri ->
                                    vm.addExcludedFolder(uri)
                                },
                                onRemoveFolder = { folder ->
                                    vm.removeExcludedFolder(folder)
                                },
                                modifier = Modifier.padding(padding)
                            )

                        } else {

                            SettingsScreen(
                                excludedFoldersCount = vm.excludedFolders.size,
                                onOpenExcludedFolders = {
                                    vm.openExcludedFolders()
                                },
                                onlineLyricsEnabled = vm.onlineLyricsEnabled,
                                onOnlineLyricsChange = {
                                    vm.updateOnlineLyricsEnabled(it)
                                },
                                miniLyricsPreviewEnabled = vm.miniLyricsPreviewEnabled,
                                onMiniLyricsPreviewChange = {
                                    vm.updateMiniLyricsPreviewEnabled(it)
                                },
                                miniPlayerEffect = vm.miniPlayerEffect,
                                onMiniPlayerEffectChange = {
                                    vm.updateMiniPlayerEffect(it)
                                },
                                lyricsAnimationSettings = vm.lyricsAnimationSettings,
                                onLyricsAnimationSettingsChange = {
                                    vm.updateLyricsAnimationSettings(it)
                                },
                                accentColorArgb = vm.accentColorArgb,
                                onAccentColorChange = { vm.updateAccentColorPreference(it) },
                                secondaryAccentColorArgb = vm.secondaryAccentColorArgb,
                                onSecondaryAccentColorChange = {
                                    vm.updateSecondaryAccentColorPreference(it)
                                },
                                musicLibrarySizeBytes = vm.musicLibrarySizeBytes,
                                appCacheSizeBytes = vm.appCacheSizeBytes,
                                totalDeviceStorageBytes = vm.totalDeviceStorageBytes,
                                modifier = Modifier.padding(padding)
                            )
                        }
                    }
                }

                if (!vm.showPlayer) {

                    NavCapsule(
                        selectedTab = vm.selectedTab,
                        onTabClick = { index ->
                            vm.selectTab(index)

                            if (index == 1 && !vm.hasPermission) {
                                permissionLauncher.launch(vm.audioPermission)
                            }
                            if (index == 2) {
                                vm.refreshStorageUsage()
                            }
                        },
                        scrollState = capsuleState,
                        playback = playback,
                        miniPlayerEffect = vm.miniPlayerEffect,
                        positionMs = { vm.positionMs },
                        onTogglePlayPause = { vm.togglePlayPause() },
                        onPreviousTrack = { vm.previousTrack() },
                        onNextTrack = { vm.nextTrack() },
                        onOpenPlayer = { vm.openPlayer() },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }


                AnimatedVisibility(
                    visible = vm.showPlayer,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {

                    PlayerScreen(
                        playback = playback,
                        currentMotionArtwork = vm.currentMotionArtwork,
                        motionArtworkHlsState = vm.motionArtworkHlsState,
                        positionMs = { vm.positionMs },
                        qualityLabel = qualityLabel,
                        qualityInfo = qualityInfo,
                        isFavorite = currentIsFavorite,
                        onClose = { vm.closePlayer() },
                        onTogglePlayPause = { vm.togglePlayPause() },
                        onNext = { vm.nextTrack() },
                        onPrevious = { vm.previousTrack() },
                        onPreviousItem = { vm.previousItem() },
                        onSeek = { position ->
                        vm.seekTo(position)
                        if (videoMode && selectedVideoUri != null) {
                            val targetVideoPosition = (
                                position - selectedVideoOffsetMs
                            ).coerceAtLeast(0L)
                            vm.forceSynchronizeVideoTo(targetVideoPosition)
                        }
                        },
                        onToggleShuffle = { vm.toggleShuffle() },
                        onCycleRepeat = { vm.cycleRepeatMode() },
                        onToggleFavorite = { vm.toggleCurrentTrackFavorite() },
                        queue = queue,
                        onPlayQueueItem = { vm.playQueueItem(it) },
                        onRemoveQueueItem = { vm.removeQueueItem(it) },
                        onPlayNextQueueItem = { vm.moveQueueItemNext(it) },
                        lyricsState = vm.lyricsState,
                        miniLyricsPreviewEnabled = vm.miniLyricsPreviewEnabled,
                        lyricsAnimationSettings = vm.lyricsAnimationSettings,
                        videoMode = videoMode,
                        videoPlayer = vm.videoPlayer,
                        videoUri = selectedVideoUri,
                        videoAspectRatio = videoState.aspectRatio,
                        videoOffsetMs = selectedVideoOffsetMs,
                        onVideoOffsetChange = { offset ->
                            playback.mediaId?.let { trackId ->
                                val boundedOffset = offset.coerceIn(-10_000L, 10_000L)
                                videoPreferences.edit()
                                    .putLong("video_offset_$trackId", boundedOffset)
                                    .apply()
                                selectedVideoOffsetMs = boundedOffset
                            }
                        },
                        onSelectVideo = selectVideoSource,
                        onToggleVideoMode = { videoMode = !videoMode },
                        onVideoUnavailable = {
                            playback.mediaId?.let { trackId ->
                                videoPreferences.edit()
                                    .remove("video_source_$trackId")
                                    .apply()
                            }
                            selectedVideoUri = null
                            videoMode = false
                        },
                        onRequestLyrics = { vm.loadLyrics() },
                        onRetryLyrics = { vm.retryLyrics() }
                    )
                }
            }
        }
    }
}