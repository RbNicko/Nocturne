package com.nocturne.player

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.data.AudioRepository
import com.nocturne.player.data.ArtworkLoader
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.data.FavoriteEntity
import com.nocturne.player.data.LibraryOrganizer
import com.nocturne.player.data.LyricsRepository
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.data.RankedTrack
import com.nocturne.player.data.SettingsStore
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.ui.theme.AppSkin
import com.nocturne.player.ui.theme.updateAccentColor
import com.nocturne.player.ui.theme.updateAppSkin
import com.nocturne.player.ui.theme.updateSecondaryAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.nocturne.player.data.DatabaseProvider
import com.nocturne.player.data.artwork.MotionArtworkRepository
import com.nocturne.player.data.MotionArtworkEntity
import kotlinx.coroutines.flow.distinctUntilChangedBy

import androidx.media3.common.util.UnstableApi
import com.nocturne.player.data.artwork.MotionArtworkHlsDownloader
import com.nocturne.player.data.artwork.MotionArtworkHlsStorage

import com.nocturne.player.data.artwork.MotionArtworkHlsState
import com.nocturne.player.data.artwork.MotionArtworkHlsService



class NocturneViewModel(application: Application) : AndroidViewModel(application) {

    internal val repository = AudioRepository(application)
    internal val settingsStore = SettingsStore(application)
    private val database = DatabaseProvider.getDatabase(application)
    internal val motionArtworkRepository = MotionArtworkRepository(
        application,
        database
    )

    private val motionArtworkHlsService =
    MotionArtworkHlsService(application)

    private var lastHlsAlbumKey: String? = null
    private var hlsPreparationJob: Job? = null

    val audioPermission: String =
        if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    var hasPermission by mutableStateOf(
        application.checkSelfPermission(audioPermission) ==
            PackageManager.PERMISSION_GRANTED
    )
        internal set

    var selectedTab by mutableIntStateOf(0)
        private set

    var searchText by mutableStateOf("")
        internal set

    var selectedLibrarySection by mutableIntStateOf(0)
        internal set

    var selectedArtist by mutableStateOf<ArtistInfo?>(null)
        private set

    var selectedAlbum by mutableStateOf<AlbumInfo?>(null)
        internal set

    var motionArtworkItems by mutableStateOf<
        List<com.nocturne.player.data.MotionArtworkEntity>
    >(emptyList())
        internal set

    var currentMotionArtwork by mutableStateOf<MotionArtworkEntity?>(null)
        private set

    var motionArtworkHlsState by mutableStateOf<MotionArtworkHlsState>(
    MotionArtworkHlsState.Idle
    )
        private set

    var isMotionArtworkLoading by mutableStateOf(false)
        internal set

    var motionArtworkImportError by mutableStateOf<String?>(null)
        internal set

    var showArtistSongs by mutableStateOf(false)
        private set

    var selectedTopPeriod by mutableIntStateOf(0)
        internal set

    var showPlayer by mutableStateOf(false)
        private set


    var showExcludedFolders by mutableStateOf(false)
        internal set


    var excludedFolders by mutableStateOf(settingsStore.getExcludedFolders())
        internal set


    var tracks by mutableStateOf<List<AudioTrack>>(emptyList())
        internal set

    var artists by mutableStateOf<List<ArtistInfo>>(emptyList())
        internal set

    var albums by mutableStateOf<List<AlbumInfo>>(emptyList())
        internal set

    var isLoading by mutableStateOf(false)
        internal set

    var topTracks by mutableStateOf<List<RankedTrack>>(emptyList())
        internal set

    var selectedPlaybackPeriod by mutableIntStateOf(0)
        internal set

    var playbackTimeDistribution by mutableStateOf(List(24) { 0 })
        internal set

    var isTopLoading by mutableStateOf(false)
        internal set

    internal var hasLoadedLibrary = false

    internal var rescanRequested = false

    val recentTracks: StateFlow<List<AudioTrack>> =
        repository.observeRecentTracks()
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList()
            )

    val favoriteTracks: StateFlow<List<FavoriteEntity>> =
        repository.observeFavoritesByType("track")
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList()
            )

    val favoriteAlbums: StateFlow<List<FavoriteEntity>> =
        repository.observeFavoritesByType("album")
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList()
            )

    private var playbackConnected = false
    private val pendingPlayback = ArrayDeque<() -> Unit>()

    internal val playbackController = PlaybackController(application) {
        playbackConnected = true
        while (pendingPlayback.isNotEmpty()) {
            pendingPlayback.removeFirst().invoke()
        }
    }

    internal val videoPlaybackController = VideoPlaybackController(application)

    val videoPlaybackState: StateFlow<VideoPlaybackState> =
        videoPlaybackController.state

    val videoPlayer: androidx.media3.exoplayer.ExoPlayer
        get() = videoPlaybackController.player

    val playbackState: StateFlow<PlaybackUiState> = playbackController.state

    val queue: StateFlow<List<QueueItem>> = playbackController.queue

    var lyricsState by mutableStateOf<LyricsUiState>(LyricsUiState.Idle)
        internal set

    var onlineLyricsEnabled by mutableStateOf(settingsStore.isOnlineLyricsEnabled())
        internal set

    var miniLyricsPreviewEnabled by mutableStateOf(settingsStore.isMiniLyricsPreviewEnabled())
        internal set

    var miniPlayerEffect by mutableStateOf(settingsStore.getMiniPlayerEffect())
        internal set

    var miniPlayerPosition by mutableStateOf(settingsStore.getMiniPlayerPosition())
        internal set

    var lyricsAnimationSettings by mutableStateOf(
        settingsStore.getLyricsAnimationSettings()
    )
        internal set

    var appSkin by mutableStateOf(AppSkin.fromStorage(settingsStore.getAppSkin()))
        internal set

    var accentColorArgb by mutableIntStateOf(settingsStore.getAccentColorArgb())
        internal set

    var secondaryAccentColorArgb by mutableIntStateOf(settingsStore.getSecondaryAccentColorArgb())
        internal set

    var useCoverPalette by mutableStateOf(settingsStore.isCoverPaletteEnabled())
        internal set

    internal var coverPaletteJob: Job? = null

    var musicLibrarySizeBytes by mutableLongStateOf(0L)
        internal set

    var appCacheSizeBytes by mutableLongStateOf(0L)
        internal set

    var totalDeviceStorageBytes by mutableLongStateOf(0L)
        internal set

    internal var lyricsJob: Job? = null
    internal var lyricsForId: String? = null

    var sleepTimerRemainingMs by mutableLongStateOf(0L)
        internal set

    internal var sleepTimerEndsAtMs: Long = 0L
    internal var sleepTimerJob: Job? = null
    internal var lastPlaybackRestored: Boolean = false

    var backupMessage by mutableStateOf<String?>(null)
        internal set

    var positionMs by mutableLongStateOf(0L)
        private set

    init {
        updateAppSkin(appSkin)
        updateAccentColor(Color(accentColorArgb))
        updateSecondaryAccentColor(Color(secondaryAccentColorArgb))
        if (useCoverPalette) {
            applyCoverPalette(playbackState.value.artworkUri)
        }
        loadLibraryIfNeeded()
        loadTopTracks()
        loadPlaybackTimeDistribution()

        viewModelScope.launch {
            var chartMediaId: String? = null
            playbackController.state.collectLatest { state ->
                positionMs = playbackController.currentPosition()

                if (state.mediaId != chartMediaId) {
                    chartMediaId = state.mediaId
                    delay(500)
                    loadPlaybackTimeDistribution()
                }

                if (state.isPlaying) {
                    var ticks = 0

                    while (true) {
                        delay(250)
                        positionMs = playbackController.currentPosition()
                        ticks++

                        if (ticks >= 8) {
                            ticks = 0
                            persistCurrentPlayback()
                        }
                    }
                } else {
                    persistCurrentPlayback()
                }
            }
        }
        viewModelScope.launch {
            playbackController.state
                .distinctUntilChangedBy { it.artworkUri }
                .collect { state ->
                    if (useCoverPalette) {
                        applyCoverPalette(state.artworkUri)
                    }
                }
        }
        viewModelScope.launch {
            playbackController.state
                .distinctUntilChangedBy { it.mediaId }
                .collect { state ->

                    if (
                        !state.hasMedia ||
                        state.artist.isBlank() ||
                        state.album.isBlank()
                    ) {
                        currentMotionArtwork = null
                        hlsPreparationJob?.cancel()
                        hlsPreparationJob = null
                        lastHlsAlbumKey = null
                        motionArtworkHlsState = MotionArtworkHlsState.Idle
                        return@collect
                    }

                    currentMotionArtwork = motionArtworkRepository.getRandomArtwork(
                        artist = state.artist,
                        album = state.album
                    )

                    val albumKey = "${state.artist.trim().lowercase()}|${state.album.trim().lowercase()}"

                    if (albumKey != lastHlsAlbumKey) {
                        lastHlsAlbumKey = albumKey

                        hlsPreparationJob?.cancel()
                        motionArtworkHlsState = MotionArtworkHlsState.Loading

                        hlsPreparationJob = viewModelScope.launch {
                            val dimensions = state.artworkUri?.let { uri ->
                                ArtworkLoader.getOriginalDimensions(
                                    getApplication(),
                                    uri
                                )
                            }

                            val targetWidth = dimensions?.width ?: 1080
                            val targetHeight = dimensions?.height ?: 1080

                            val result = motionArtworkHlsService.prepare(
                                artist = state.artist,
                                album = state.album,
                                targetWidth = targetWidth,
                                targetHeight = targetHeight
                            )

                            if (lastHlsAlbumKey == albumKey) {
                                motionArtworkHlsState = result
                            }
                        }
                    }
                }
        }
    }
    fun selectTab(index: Int) {
        selectedAlbum = null
        selectedArtist = null
        showArtistSongs = false
        showExcludedFolders = false
        showPlayer = false

        selectedTab = index
        if (index == 0) {
            loadTopTracks()
            loadPlaybackTimeDistribution()
        }
    }

    fun openArtist(artist: ArtistInfo) {
        showArtistSongs = false
        selectedArtist = artist
    }

    fun closeArtist() {
        selectedArtist = null
        showArtistSongs = false
    }

    fun openArtistSongs() {
        showArtistSongs = true
    }

    fun closeArtistSongs() {
        showArtistSongs = false
    }

    val canGoBack: Boolean
        get() = showPlayer ||
            showExcludedFolders ||
            selectedAlbum != null ||
            showArtistSongs ||
            selectedArtist != null ||
            selectedTab != 0

    fun goBack() {
        when {
            showPlayer -> showPlayer = false

            showExcludedFolders -> showExcludedFolders = false

            selectedAlbum != null -> selectedAlbum = null

            showArtistSongs && selectedArtist != null ->
                showArtistSongs = false

            selectedArtist != null -> closeArtist()

            selectedTab != 0 -> selectTab(0)
        }
    }

    fun playSelectedAlbum(shuffle: Boolean) {
        val album = selectedAlbum ?: return

        val request: () -> Unit = {
            viewModelScope.launch {
                val albumTracks = repository.getTracksByAlbum(
                    albumName = album.title,
                    artistName = album.artist
                )

                if (albumTracks.isNotEmpty()) {
                    playbackController.playTracks(
                        tracks = albumTracks,
                        startIndex = 0,
                        shuffle = shuffle
                    )
                }
            }
        }

        runWhenConnected(request)
    }

    internal fun runWhenConnected(action: () -> Unit) {
        if (playbackConnected) {
            action()
        } else {
            pendingPlayback.addLast(action)
        }
    }

    fun playTracks(
        tracks: List<AudioTrack>,
        startIndex: Int,
        shuffle: Boolean = false
    ) {
        runWhenConnected {
            playbackController.playTracks(
                tracks = tracks,
                startIndex = startIndex,
                shuffle = shuffle
            )
        }
    }

    fun togglePlayPause() {
        runWhenConnected { playbackController.togglePlayPause() }
    }

    fun playQueueItem(index: Int) {
        playbackController.playQueueItem(index)
    }

    fun removeQueueItem(index: Int) {
        playbackController.removeQueueItem(index)
    }

    fun moveQueueItemNext(index: Int) {
        playbackController.moveQueueItemNext(index)
    }

    fun moveQueueItem(index: Int, targetIndex: Int) {
        playbackController.moveQueueItem(index, targetIndex)
    }

    fun openPlayer() {
        if (playbackState.value.hasMedia) {
            showPlayer = true
        }
    }

    fun closePlayer() {
        showPlayer = false
    }

    fun nextTrack() {
        playbackController.next()
    }

    fun previousTrack() {
        playbackController.previous()
    }

    fun previousItem() {
        playbackController.previousItem()
    }

    fun seekTo(positionMs: Long) {
        playbackController.seekTo(positionMs)


        this.positionMs = positionMs
    }

    fun toggleShuffle() {
        playbackController.toggleShuffle()
    }

    fun cycleRepeatMode() {
        playbackController.cycleRepeatMode()
    }

    fun toggleCurrentTrackFavorite() {
        val mediaId = playbackState.value.mediaId ?: return

        val track = tracks.firstOrNull { it.id.toString() == mediaId }
            ?: return

        toggleTrackFavorite(track)
    }

    override fun onCleared() {
        coverPaletteJob?.cancel()
        persistCurrentPlayback()
        sleepTimerJob?.cancel()
        videoPlaybackController.release()
        playbackController.release()
        super.onCleared()
    }
}