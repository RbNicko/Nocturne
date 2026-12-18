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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.LibraryOrganizer
import com.nocturne.player.data.AudioQualityReader
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.components.CircularRevealContent
import com.nocturne.player.ui.components.FreeCapsule
import com.nocturne.player.ui.components.LaunchIntroOverlay
import com.nocturne.player.ui.components.NavCapsule
import com.nocturne.player.ui.components.rememberCapsuleScrollState
import com.nocturne.player.sync.AudioVideoSync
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
import kotlin.math.max
import kotlin.math.roundToInt

private sealed interface AppDestination {
    val depth: Int

    data class Album(val album: AlbumInfo) : AppDestination {
        override val depth: Int get() = 2
    }

    data class ArtistSongs(val artist: ArtistInfo) : AppDestination {
        override val depth: Int get() = 2
    }

    data class Artist(val artist: ArtistInfo) : AppDestination {
        override val depth: Int get() = 1
    }

    object ExcludedFolders : AppDestination {
        override val depth: Int get() = 1
    }

    data class Tab(val index: Int) : AppDestination {
        override val depth: Int get() = 0
    }
}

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

    var playerDragY by remember { mutableFloatStateOf(0f) }
    var targetCoverRect by remember { mutableStateOf<Rect?>(null) }
    var coverMorph by remember { mutableStateOf<CoverMorph?>(null) }
    var wasShowingPlayer by remember { mutableStateOf(false) }
    var showIntro by remember { mutableStateOf(true) }
    var showExtendedMiniPlayer by remember { mutableStateOf(false) }
    var tabRevealOrigin by remember { mutableStateOf<Offset?>(null) }
    var tabBounds by remember {
        mutableStateOf(listOf(Rect.Zero, Rect.Zero, Rect.Zero))
    }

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

    val destination: AppDestination = when {
        selectedAlbum != null -> AppDestination.Album(selectedAlbum)
        selectedArtist != null && vm.showArtistSongs -> AppDestination.ArtistSongs(selectedArtist)
        selectedArtist != null -> AppDestination.Artist(selectedArtist)
        vm.selectedTab == 2 && vm.showExcludedFolders -> AppDestination.ExcludedFolders
        else -> AppDestination.Tab(vm.selectedTab)
    }

    val currentTrack = remember(playback.mediaId, vm.tracks) {
        vm.tracks.firstOrNull { it.id.toString() == playback.mediaId }
    }

    val context = LocalContext.current

    val mainArtistName = remember(currentTrack) {
        currentTrack?.let { LibraryOrganizer.getMainArtist(it) }
    }
    val artistTarget = remember(mainArtistName, vm.artists) {
        mainArtistName?.let { name ->
            vm.artists.firstOrNull { it.name.equals(name, ignoreCase = true) }
        }
    }
    val albumTarget = remember(currentTrack, mainArtistName, vm.albums) {
        currentTrack?.let { track ->
            vm.albums.firstOrNull { album ->
                album.title.equals(track.album, ignoreCase = true) &&
                    album.artist.equals(mainArtistName, ignoreCase = true)
            }
        }
    }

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

    val currentIsFavorite = remember(playback.mediaId, favoriteTracks) {
        favoriteTracks.any { it.itemId == playback.mediaId }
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
    // Kept across songs: once enabled, video stays enabled for every track
    // that has a linked video.
    var videoMode by remember { mutableStateOf(false) }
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
    // Offset found automatically by comparing the spectra of both files.
    var autoVideoOffsetMs by remember(playback.mediaId, selectedVideoUri) {
        mutableStateOf(0L)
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
        val uri = selectedVideoUri
        if (uri != null) {
            val startAt = (
                vm.currentAudioPositionMs() - selectedVideoOffsetMs - autoVideoOffsetMs
            ).coerceAtLeast(0L)
            vm.loadVideo(
                uri = uri,
                startPositionMs = startAt,
                playWhenReady = videoMode && playback.isPlaying
            )
        } else {
            vm.clearVideo()
        }
    }

    LaunchedEffect(
        playback.mediaId,
        selectedVideoUri,
        videoMode,
        currentTrack?.uri
    ) {
        autoVideoOffsetMs = 0L

        val uri = selectedVideoUri
        val audioUri = currentTrack?.uri
        val mediaId = playback.mediaId

        if (videoMode && uri != null && audioUri != null && !mediaId.isNullOrBlank()) {
            autoVideoOffsetMs = AudioVideoSync.findOffset(
                context = appContext,
                audioUri = audioUri,
                videoUri = uri,
                cacheKey = "$mediaId|$uri"
            )
        }
    }

    LaunchedEffect(
        videoMode,
        playback.isPlaying,
        selectedVideoUri,
        selectedVideoOffsetMs,
        autoVideoOffsetMs
    ) {
        val offset = selectedVideoOffsetMs + autoVideoOffsetMs
        if (selectedVideoUri == null || !videoMode) {
            vm.pauseVideo()
            vm.resetVideoPlaybackSpeed()
        } else if (playback.isPlaying) {
            vm.resumeVideoSynchronized(offset)
        } else {
            vm.pauseVideo()
            vm.resetVideoPlaybackSpeed()
            vm.seekVideoTo(
                (vm.currentAudioPositionMs() - offset).coerceAtLeast(0L)
            )
        }
    }

    LaunchedEffect(
        videoMode,
        selectedVideoUri,
        selectedVideoOffsetMs,
        autoVideoOffsetMs,
        playback.mediaId,
        playback.isPlaying
    ) {
        if (!videoMode || selectedVideoUri == null || !playback.isPlaying) {
            vm.resetVideoPlaybackSpeed()
            return@LaunchedEffect
        }

        val offset = selectedVideoOffsetMs + autoVideoOffsetMs

        while (true) {
            val audioPosition = vm.currentAudioPositionMs()
            val targetVideoPosition = (audioPosition - offset).coerceAtLeast(0L)

            vm.synchronizeVideoTo(
                targetPositionMs = targetVideoPosition,
                toleranceMs = 1000L
            )

            kotlinx.coroutines.delay(250L)
        }
    }

    BackHandler(enabled = vm.canGoBack) {
        vm.goBack()
    }

    LaunchedEffect(destination) {
        if (destination !is AppDestination.Tab) {
            tabRevealOrigin = null
        }
    }

    LaunchedEffect(vm.showPlayer) {
        if (vm.showPlayer) {
            showExtendedMiniPlayer = false
        }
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

    LaunchedEffect(vm.showPlayer) {
        if (vm.showPlayer) {
            playerDragY = 0f
            coverMorph = null
            showExtendedMiniPlayer = false
            wasShowingPlayer = true
        } else if (wasShowingPlayer) {
            wasShowingPlayer = false
            val target = targetCoverRect
            if (target != null && target.width > 0f) {
                coverMorph = CoverMorph(
                    artworkUri = playback.artworkUri,
                    startDragY = playerDragY,
                    target = target
                )
            }
        }
    }

    val currentTextStyle = LocalTextStyle.current
    CompositionLocalProvider(
        LocalTextStyle provides if (isPixelSkin) {
            currentTextStyle.copy(fontFamily = PixelFontFamily)
        } else {
            currentTextStyle
        }
    ) {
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


                AnimatedContent(
                    targetState = destination,
                    transitionSpec = {
                        val initial = initialState
                        val target = targetState
                        when {
                            target.depth > initial.depth -> pushForwardTransform()
                            target.depth < initial.depth -> pushBackTransform()
                            initial is AppDestination.Tab && target is AppDestination.Tab ->
                                tabRevealTransform()
                            else -> fadeThroughTransform()
                        }
                    },
                    label = "appScreen",
                    modifier = Modifier.fillMaxSize()
                ) { dest ->
                    when (dest) {
                        is AppDestination.Album -> AlbumDetailScreen(
                            album = dest.album,
                            onBack = { vm.closeAlbum() },
                            onShuffle = { vm.playSelectedAlbum(shuffle = true) },
                            onPlay = { vm.playSelectedAlbum(shuffle = false) },
                            onFavorite = { vm.toggleAlbumFavorite(dest.album) },
                            isFavorite = favoriteAlbums.any {
                                it.itemId == vm.albumFavoriteId(dest.album)
                            },
                            onPlayTrack = { index ->
                                vm.playTracks(dest.album.tracks, index)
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
                                vm.setPrimaryMotionArtwork(id, dest.album)
                            },
                            onDeleteMotionArtwork = { id ->
                                vm.deleteMotionArtwork(id, dest.album)
                            },
                            modifier = Modifier
                        )

                        is AppDestination.ArtistSongs -> ArtistSongsScreen(
                            artist = dest.artist,
                            tracks = vm.tracks,
                            onBack = { vm.closeArtistSongs() },
                            modifier = Modifier.padding(padding)
                        )

                        is AppDestination.Artist -> ArtistDetailScreen(
                            artist = dest.artist,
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

                        AppDestination.ExcludedFolders -> ExcludedFoldersScreen(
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

                        is AppDestination.Tab -> CircularRevealContent(
                            origin = tabRevealOrigin
                        ) {
                            when (dest.index) {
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

                            else -> SettingsScreen(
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
                                miniPlayerPosition = vm.miniPlayerPosition,
                                onMiniPlayerPositionChange = {
                                    vm.updateMiniPlayerPosition(it)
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
                                useCoverPalette = vm.useCoverPalette,
                                onUseCoverPaletteChange = {
                                    vm.updateCoverPalettePreference(it)
                                },
                                appSkin = vm.appSkin,
                                onAppSkinChange = { vm.updateAppSkinPreference(it) },
                                musicLibrarySizeBytes = vm.musicLibrarySizeBytes,
                                appCacheSizeBytes = vm.appCacheSizeBytes,
                                totalDeviceStorageBytes = vm.totalDeviceStorageBytes,
                                backupMessage = vm.backupMessage,
                                onExportBackup = { uri -> vm.exportBackup(uri) },
                                onImportBackup = { uri -> vm.importBackup(uri) },
                                onDismissBackupMessage = { vm.dismissBackupMessage() },
                                modifier = Modifier.padding(padding)
                            )
                            }
                        }
                    }
                }

                if (!vm.showPlayer) {

                    NavCapsule(
                        selectedTab = vm.selectedTab,
                        onTabClick = { index ->
                            if (index != vm.selectedTab && destination is AppDestination.Tab) {
                                tabRevealOrigin = tabBounds.getOrNull(index)?.center
                            }
                            showExtendedMiniPlayer = false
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
                        onCoverBoundsChanged = { targetCoverRect = it },
                        onOpenExtended = { showExtendedMiniPlayer = true },
                        expanded = showExtendedMiniPlayer && playback.hasMedia,
                        onCollapseExtended = { showExtendedMiniPlayer = false },
                        onSeek = { position -> vm.seekTo(position) },
                        showMiniPlayerBar = vm.miniPlayerPosition != "FREE_CAPSULE",
                        freeCapsuleActive = vm.miniPlayerPosition == "FREE_CAPSULE",
                        onTabBoundsChanged = { index, rect ->
                            tabBounds = tabBounds.toMutableList().also {
                                if (index in it.indices) it[index] = rect
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                if (
                    vm.miniPlayerPosition == "FREE_CAPSULE" &&
                    playback.hasMedia &&
                    !showIntro
                ) {
                    FreeCapsule(
                        playback = playback,
                        active = !vm.showPlayer,
                        onOpenPlayer = { vm.openPlayer() },
                        onTogglePlayPause = { vm.togglePlayPause() },
                        onNextTrack = { vm.nextTrack() },
                        onPreviousTrack = { vm.previousTrack() }
                    )
                }

                AnimatedVisibility(
                    visible = vm.showPlayer,
                    enter = slideInVertically(
                        animationSpec = tween(
                            durationMillis = Motion.SCREEN_ENTER_MS,
                            easing = Motion.Emphasized
                        ),
                        initialOffsetY = { it }
                    ) + fadeIn(tween(durationMillis = Motion.FADE_IN_MS)),
                    exit = slideOutVertically(
                        animationSpec = tween(
                            durationMillis = Motion.SCREEN_EXIT_MS,
                            easing = Motion.Emphasized
                        ),
                        targetOffsetY = { it }
                    ) + fadeOut(tween(durationMillis = Motion.FADE_OUT_MS))
                ) {

                    PlayerScreen(
                        playback = playback,
                        currentTrack = currentTrack,
                        canGoToArtist = artistTarget != null,
                        canGoToAlbum = albumTarget != null,
                        onGoToArtist = {
                            artistTarget?.let { artist ->
                                vm.closePlayer()
                                vm.closeAlbum()
                                vm.openArtist(artist)
                            }
                        },
                        onGoToAlbum = {
                            albumTarget?.let { album ->
                                vm.closePlayer()
                                vm.closeArtist()
                                vm.openAlbum(album)
                            }
                        },
                        currentMotionArtwork = vm.currentMotionArtwork,
                        motionArtworkHlsState = vm.motionArtworkHlsState,
                        positionMs = { vm.positionMs },
                        qualityLabel = qualityLabel,
                        qualityInfo = qualityInfo,
                        isFavorite = currentIsFavorite,
                        closing = coverMorph != null,
                        onDragOffsetChange = { playerDragY = it },
                        onClose = { vm.closePlayer() },
                        onTogglePlayPause = { vm.togglePlayPause() },
                        onNext = { vm.nextTrack() },
                        onPrevious = { vm.previousTrack() },
                        onPreviousItem = { vm.previousItem() },
                        onSeek = { position ->
                        vm.seekTo(position)
                        if (videoMode && selectedVideoUri != null) {
                            val targetVideoPosition = (
                                position - selectedVideoOffsetMs - autoVideoOffsetMs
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
                        onMoveQueueItem = { index, targetIndex ->
                            vm.moveQueueItem(index, targetIndex)
                        },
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
                        },
                        onRequestLyrics = { vm.loadLyrics() },
                        onRetryLyrics = { vm.retryLyrics() },
                        sleepTimerRemainingMs = vm.sleepTimerRemainingMs,
                        onSetSleepTimer = { minutes -> vm.setSleepTimer(minutes) }
                    )
                }

                coverMorph?.let { morph ->
                    CoverMorphOverlay(
                        morph = morph,
                        onFinished = { coverMorph = null }
                    )
                }

                if (showIntro) {
                    LaunchIntroOverlay(
                        onFinished = { showIntro = false }
                    )
                }
            }
        }
    }
    }
}

private data class CoverMorph(
    val artworkUri: Uri?,
    val startDragY: Float,
    val target: Rect
)

@Composable
private fun CoverMorphOverlay(
    morph: CoverMorph,
    onFinished: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    LaunchedEffect(morph) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = Motion.SCREEN_EXIT_MS + 80,
                easing = Motion.Emphasized
            )
        )
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
    ) {
        val w = rootSize.width.toFloat()
        val h = rootSize.height.toFloat()
        val targetSize = morph.target.width

        if (w > 0f && h > 0f && targetSize > 0f) {
            val p = progress.value
            val startSize = max(w, h)
            val size = startSize + (targetSize - startSize) * p
            val startCx = w / 2f
            val startCy = h / 2f + morph.startDragY
            val cx = startCx + (morph.target.center.x - startCx) * p
            val cy = startCy + (morph.target.center.y - startCy) * p
            val scale = size / targetSize

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            morph.target.left.roundToInt(),
                            morph.target.top.roundToInt()
                        )
                    }
                    .size(with(density) { targetSize.toDp() })
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = cx - morph.target.center.x
                        translationY = cy - morph.target.center.y
                    }
                    .clip(CircleShape)
                    .background(SurfaceDark)
            ) {
                AlbumArt(
                    artworkUri = morph.artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    sizePx = 512
                )
            }
        }
    }
}