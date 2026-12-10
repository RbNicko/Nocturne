package com.nocturne.player.ui.screens

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import android.media.AudioManager
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.QueueItem
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.components.readVolumeText
import com.nocturne.player.ui.components.rememberArtworkColor
import com.nocturne.player.ui.components.rememberArtworkPalette
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings

@Composable
fun PlayerScreen(
    playback: PlaybackUiState,
    positionMs: () -> Long,
    qualityLabel: String?,
    qualityInfo: AudioQualityInfo?,
    isFavorite: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onPreviousItem: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    queue: List<QueueItem>,
    onPlayQueueItem: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onPlayNextQueueItem: (Int) -> Unit,
    lyricsState: LyricsUiState,
    miniLyricsPreviewEnabled: Boolean,
    lyricsAnimationSettings: LyricsAnimationSettings,
    videoMode: Boolean,
    videoPlayer: androidx.media3.exoplayer.ExoPlayer?,
    videoUri: android.net.Uri?,
    videoAspectRatio: Float,
    videoOffsetMs: Long,
    onVideoOffsetChange: (Long) -> Unit,
    onSelectVideo: () -> Unit,
    onToggleVideoMode: () -> Unit,
    onVideoUnavailable: () -> Unit,
    onRequestLyrics: () -> Unit,
    onRetryLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // VibraciÃ³n leve en los botones y marcada al cambiar de canciÃ³n.
    fun tick() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun strongTick() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // ---- Colores de la portada ----

    val dominant = rememberArtworkColor(playback.artworkUri)
    val scrimColor = lerp(dominant, Color.Black, 0.75f)
    val seekColor = lerp(dominant, Color.White, 0.5f)

    val palette = rememberArtworkPalette(playback.artworkUri)

    // Colores de las ondas de la barra (mÃ¡ximo 3); los muy oscuros se aclaran.
    val waveColors = remember(palette) {
        palette
            .map {
                if (it.luminance() < 0.25f) lerp(it, Color.White, 0.35f) else it
            }
            .distinct()
            .take(3)
    }

    // ---- Estado de la pantalla ----

    // PosiciÃ³n (0..1) donde el usuario arrastra la barra; null si no arrastra.
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    var showQuality by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var immersiveLyrics by remember { mutableStateOf(false) }
    var showVideoOffsetDialog by remember { mutableStateOf(false) }

    // Con una hoja abierta, o letras inmersivas, los gestos de la pantalla quedan desactivados.
    val anySheetOpen = showQuality || showQueue || immersiveLyrics

    // Modo inmersivo: solo se ve la portada.
    var immersive by remember { mutableStateOf(false) }

    var screenWidthPx by remember { mutableIntStateOf(0) }
    var screenHeightPx by remember { mutableIntStateOf(0) }

    // GeometrÃ­a del espacio reservado para las letras compactas.
    var compactLyricsTopPx by remember { mutableIntStateOf(0) }
    var compactLyricsHeightPx by remember { mutableIntStateOf(0) }

    // Deslizar hacia abajo (cerrar) o hacia arriba (cola).
    var dragY by remember { mutableFloatStateOf(0f) }
    var rawDrag by remember { mutableFloatStateOf(0f) }

    // Deslizar la portada hacia los lados.
    var coverDragX by remember { mutableFloatStateOf(0f) }

    // InclinaciÃ³n del telÃ©fono (efecto de profundidad en la portada).
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val parallaxX = with(density) { 14.dp.toPx() }
    val parallaxY = with(density) { 10.dp.toPx() }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = (-event.values[0] / 9.81f).coerceIn(-1f, 1f)
                val z = ((event.values[2] / 9.81f) - 0.3f).coerceIn(-1f, 1f)

                tiltX += (x - tiltX) * 0.08f
                tiltY += (z - tiltY) * 0.08f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (accelerometer != null) {
            sensorManager?.registerListener(
                listener,
                accelerometer,
                SensorManager.SENSOR_DELAY_UI
            )
        }

        onDispose { sensorManager?.unregisterListener(listener) }
    }

    BackHandler(enabled = immersive || immersiveLyrics) {
        if (immersiveLyrics) {
            immersiveLyrics = false
        } else {
            immersive = false
        }
    }
    LaunchedEffect(playback.mediaId) {
        if (playback.mediaId != null) onRequestLyrics()
    }

    val closeDragState = rememberDraggableState { delta ->
        rawDrag += delta
        dragY = rawDrag.coerceAtLeast(0f)
    }

    val coverDragState = rememberDraggableState { delta ->
        coverDragX += delta
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged {
                screenWidthPx = it.width
                screenHeightPx = it.height
            }
            .graphicsLayer {
                translationY = dragY
                alpha = 1f - (dragY / screenHeightPx.coerceAtLeast(1))
                    .coerceIn(0f, 1f) * 0.4f
            }
            .background(Color.Black)
            .pointerInput(Unit) { detectTapGestures { } }
            .draggable(
                state = closeDragState,
                orientation = Orientation.Vertical,
                enabled = !anySheetOpen,
                onDragStarted = { rawDrag = 0f },
                onDragStopped = { velocity ->
                    val closeDistance = screenHeightPx * 0.22f
                    val queueDistance = with(density) { 120.dp.toPx() }

                    if (dragY > closeDistance || velocity > 1800f) {
                        onClose()

                    } else {

                        if (-rawDrag > queueDistance || velocity < -1800f) {
                            strongTick()
                            showQueue = true
                        }

                        animate(
                            initialValue = dragY,
                            targetValue = 0f,
                            animationSpec = spring()
                        ) { value, _ -> dragY = value }

                        rawDrag = 0f
                    }
                }
            )
    ) {

        PlayerBackgroundLayer(
            artworkUri = playback.artworkUri,
            scrimColor = scrimColor,
            palette = palette,
            isPlaying = playback.isPlaying,
            tiltX = tiltX,
            tiltY = tiltY,
            parallaxX = parallaxX,
            parallaxY = parallaxY,
            coverDragX = coverDragX,
            screenWidthPx = screenWidthPx
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = {
                            tick()
                            immersive = !immersive
                        }
                    )
                }
                .draggable(
                    state = coverDragState,
                    orientation = Orientation.Horizontal,
                    enabled = !anySheetOpen,
                    onDragStopped = { velocity ->
                        val threshold = screenWidthPx * 0.22f

                        when {
                            coverDragX < -threshold || velocity < -1500f -> {
                                strongTick()
                                onNext()
                            }

                            coverDragX > threshold || velocity > 1500f -> {
                                strongTick()
                                onPreviousItem()
                            }
                        }

                        animate(
                            initialValue = coverDragX,
                            targetValue = 0f,
                            animationSpec = spring()
                        ) { value, _ -> coverDragX = value }
                    }
                )
        )

        if (videoMode && videoPlayer != null && videoUri != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.82f))
                )

                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val maxVideoWidth = maxWidth
                    val maxVideoHeight = maxHeight

                    val videoWidth = minOf(
                        maxVideoWidth,
                        maxVideoHeight * videoAspectRatio
                    )

                    val videoHeight = videoWidth / videoAspectRatio

                    VideoPlayerSurface(
                        player = videoPlayer,
                        modifier = Modifier
                            .width(videoWidth)
                            .height(videoHeight)
                            .offset(y = (-84).dp)
                    )
                    if (miniLyricsPreviewEnabled && !showLyrics) {
                        MiniLyricsPreview(
                            lyricsState = lyricsState,
                            lyricsAnimationSettings = lyricsAnimationSettings,
                            positionMs = positionMs(),
                            visible = true,
                            singleLine = true,
                            modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(
                                y = ((maxHeight - videoHeight) / 2) +
                                videoHeight - 84.dp + 8.dp
                            )
                        .padding(horizontal = 24.dp)
                        )
                    }
                }
            }
        }

        ImmersiveLyricsLayer(
            visible = showLyrics && immersiveLyrics && !videoMode,
            lyricsAnimationSettings = lyricsAnimationSettings,
            state = lyricsState,
            positionMs = positionMs,
            onSeek = { ms ->
                tick()
                onSeek(ms)
            },
            onRetry = onRetryLyrics,
            onDismiss = {
                showLyrics = false
                immersiveLyrics = false
            },
            modifier = Modifier.fillMaxSize()
)

        // 6. Contenido.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {

            // ---- Barra superior ----

            PlayerHeaderLayer(
                album = playback.album,
                immersive = immersive,
                immersiveLyrics = immersiveLyrics,
                videoMode = videoMode,
                videoAssigned = videoUri != null,
                onSelectVideo = onSelectVideo,
                onOpenVideoOffset = { showVideoOffsetDialog = true },
                onBack = {
                    tick()
                    if (immersiveLyrics) {
                        immersiveLyrics = false
                    } else {
                        onClose()
                    }
                }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        compactLyricsTopPx =
                            coordinates.positionInRoot().y.roundToInt()

                        compactLyricsHeightPx = coordinates.size.height
                    }
            )
                // ---- 3. Capa de controles del reproductor ----
                PlayerControlsLayer(
                    playback = playback,
                    positionMs = positionMs,
                    progress = {
                        fractionOf(positionMs(), playback.durationMs)
                    },
                    qualityLabel = qualityLabel,
                    isFavorite = isFavorite,
                    dragFraction = dragFraction,
                    seekColor = seekColor,
                    waveColors = waveColors,
                    showLyrics = showLyrics && !videoMode,
                    videoMode = videoMode,
                    showMiniLyricsPreview = miniLyricsPreviewEnabled && !videoMode,
                    lyricsState = lyricsState,
                    lyricsAnimationSettings = lyricsAnimationSettings,
                    immersive = immersive,
                    immersiveLyrics = immersiveLyrics,

                    onDragChange = { dragFraction = it },
                    onSeek = onSeek,

                    onToggleFavorite = {
                        onToggleFavorite()
                    },
                    onToggleLyrics = {
                        if (showLyrics) {
                            immersiveLyrics = true
                        } else {
                            showLyrics = true
                        }
                    },
                    onExitLyrics = {
                        showLyrics = false
                        immersiveLyrics = false
                    },
                    onShowQuality = {
                        showQuality = true
                    },

                    onTogglePlayPause = onTogglePlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,

                    onVolumeClick = {
                        context
                            .getSystemService(AudioManager::class.java)
                            ?.adjustStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                AudioManager.ADJUST_SAME,
                                AudioManager.FLAG_SHOW_UI
                            )
                    },

                    onToggleVideoMode = onToggleVideoMode,
                    onTick = {
                        tick()
                    }
                )
            }

        val volumeText = remember(showQuality) { readVolumeText(context) }

        OverlayLayer(
            compactLyricsTopPx = compactLyricsTopPx,
            compactLyricsHeight = with(density) { compactLyricsHeightPx.toDp() },
            showLyrics = showLyrics && !videoMode,
            immersiveLyrics = immersiveLyrics,
            lyricsState = lyricsState,
            lyricsAnimationSettings = lyricsAnimationSettings,
            positionMs = positionMs,
            onSeek = { ms ->
            tick()
            onSeek(ms)
             },
            onRetryLyrics = onRetryLyrics,
            onDismissLyrics = {
                showLyrics = false
                immersiveLyrics = false
            },
            showQuality = showQuality,
            volumeText = volumeText,
            qualityInfo = qualityInfo,
            qualityLabel = qualityLabel,
            onDismissQuality = { showQuality = false },
            showQueue = showQueue,
            playback = playback,
            queue = queue,
            onDismissQueue = { showQueue = false },
            onPlayQueueItem = onPlayQueueItem,
            onRemoveQueueItem = onRemoveQueueItem,
            onPlayNextQueueItem = onPlayNextQueueItem,
            onTick = { tick() },
            onStrongTick = { strongTick() }
        )

        if (showVideoOffsetDialog) {
            VideoOffsetDialog(
                initialOffsetMs = videoOffsetMs,
                onDismiss = { showVideoOffsetDialog = false },
                onApply = { offset ->
                    onVideoOffsetChange(offset)
                    showVideoOffsetDialog = false
                }
            )
        }
    }
}
