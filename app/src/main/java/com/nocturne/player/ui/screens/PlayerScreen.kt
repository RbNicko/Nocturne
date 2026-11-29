package com.nocturne.player.ui.screens

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.QueueItem
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.components.AudioQualityDetails
import com.nocturne.player.ui.components.GlassSheet
import com.nocturne.player.ui.components.LyricsContent
import com.nocturne.player.ui.components.QueueContent
import com.nocturne.player.ui.components.SmokeBackground
import com.nocturne.player.ui.components.readVolumeText
import com.nocturne.player.ui.components.rememberArtworkColor
import com.nocturne.player.ui.components.rememberArtworkPalette
import kotlin.math.abs
import kotlin.math.max

/**
 * Pantalla de reproducción.
 *
 * Gestos:
 * - Deslizar hacia abajo: cierra el reproductor.
 * - Deslizar hacia arriba: abre la cola de reproducción.
 * - Botón de comillas: letra de la canción.
 * - Deslizar la portada hacia los lados: siguiente / anterior.
 * - Tocar la portada: oculta o muestra los controles.
 */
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
    lyricsState: LyricsUiState,
    onRequestLyrics: () -> Unit,
    onRetryLyrics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    // Vibración leve en los botones y marcada al cambiar de canción.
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

    // Colores de las ondas de la barra (máximo 3); los muy oscuros se aclaran.
    val waveColors = remember(palette) {
        palette
            .map {
                if (it.luminance() < 0.25f) lerp(it, Color.White, 0.35f) else it
            }
            .distinct()
            .take(3)
    }

    // ---- Estado de la pantalla ----

    // Posición (0..1) donde el usuario arrastra la barra; null si no arrastra.
    var dragFraction by remember { mutableStateOf<Float?>(null) }

    var showQuality by remember { mutableStateOf(false) }
    var showQueue by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    // Con una hoja abierta, los gestos de la pantalla quedan desactivados.
    val anySheetOpen = showQuality || showQueue || showLyrics

    // Modo inmersivo: solo se ve la portada.
    var immersive by remember { mutableStateOf(false) }

    var screenWidthPx by remember { mutableIntStateOf(0) }
    var screenHeightPx by remember { mutableIntStateOf(0) }

    // Deslizar hacia abajo (cerrar) o hacia arriba (cola).
    var dragY by remember { mutableFloatStateOf(0f) }
    var rawDrag by remember { mutableFloatStateOf(0f) }

    // Deslizar la portada hacia los lados.
    var coverDragX by remember { mutableFloatStateOf(0f) }

    // Inclinación del teléfono (efecto de profundidad en la portada).
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val parallaxX = with(density) { 14.dp.toPx() }
    val parallaxY = with(density) { 10.dp.toPx() }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(SensorManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                // Gravedad normalizada; se suaviza para que no tiemble.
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

    // El gesto de atrás sale primero del modo inmersivo.
    BackHandler(enabled = immersive) { immersive = false }

    // Al abrir la letra (o al cambiar de canción con la letra abierta) se busca.
    LaunchedEffect(playback.mediaId, showLyrics) {
        if (showLyrics) onRequestLyrics()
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
            // La pantalla sigue al dedo y se desvanece un poco al bajar.
            .graphicsLayer {
                translationY = dragY
                alpha = 1f - (dragY / screenHeightPx.coerceAtLeast(1))
                    .coerceIn(0f, 1f) * 0.4f
            }
            .background(Color.Black)
            // Evita que los toques atraviesen la pantalla hacia lo que hay detrás.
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

                        // Cierra; la animación de salida continúa desde donde
                        // el usuario soltó la pantalla.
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

        // 1. Portada, con cambio suave entre canciones. Se desplaza un poco
        //    con el dedo (al deslizar) y con la inclinación del teléfono.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = tiltX * parallaxX + coverDragX * 0.5f
                    translationY = tiltY * parallaxY

                    // Un poco más grande para que no se vean los bordes al moverla.
                    scaleX = 1.06f
                    scaleY = 1.06f

                    alpha = 1f - (abs(coverDragX) / max(screenWidthPx, 1)) * 0.5f
                }
        ) {
            Crossfade(
                targetState = playback.artworkUri,
                animationSpec = tween(durationMillis = 500),
                label = "cover"
            ) { uri ->
                CoverLayer(
                    artworkUri = uri,
                    fallbackColor = scrimColor
                )
            }
        }

        // 2. Sombra superior, para que se lean los botones y el texto.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )

        // 3. Tinte oscuro con el color de la portada.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.50f to Color.Transparent,
                        0.70f to scrimColor.copy(alpha = 0.60f),
                        1.00f to scrimColor.copy(alpha = 0.96f)
                    )
                )
        )

        // 4. Humo animado con los colores de la portada, detrás de los controles.
        SmokeBackground(
            colors = palette,
            isPlaying = playback.isPlaying,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.58f)
        )

        // 5. Zona de gestos sobre la portada: tocar (modo inmersivo) y
        //    deslizar hacia los lados (cambiar de canción).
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

        // 6. Contenido.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {

            // ---- Barra superior ----

            AnimatedVisibility(
                visible = !immersive,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    GlassCircleButton(
                        icon = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Cerrar",
                        onClick = {
                            tick()
                            onClose()
                        },
                        size = 52.dp,
                        fill = DarkGlassFill
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "NOW PLAYING",
                            color = Color.White.copy(alpha = 0.95f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )

                        Text(
                            text = playback.album,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }

                    GlassCircleButton(
                        icon = Icons.Filled.MoreVert,
                        contentDescription = "Más opciones",
                        onClick = { },
                        size = 52.dp,
                        fill = DarkGlassFill
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // ---- Título, barra de progreso y controles ----

            AnimatedVisibility(
                visible = !immersive,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 }
            ) {
                Column {

                    // Título, artista y botones

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            MarqueeTitle(text = playback.title)

                            Text(
                                text = playback.artist,
                                color = Color.White.copy(alpha = 0.62f),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        GlassCircleButton(
                            icon = if (isFavorite) {
                                Icons.Filled.Favorite
                            } else {
                                Icons.Filled.FavoriteBorder
                            },
                            contentDescription = "Favorita",
                            onClick = {
                                tick()
                                onToggleFavorite()
                            },
                            size = 56.dp,
                            tint = if (isFavorite) Color(0xFFFF5C7C) else Color.White
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        GlassCircleButton(
                            icon = Icons.Filled.FormatQuote,
                            contentDescription = "Letra",
                            onClick = {
                                tick()
                                showLyrics = true
                            },
                            size = 56.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Barra de progreso (con ondas) y tiempos

                    SeekBar(
                        progress = {
                            fractionOf(positionMs(), playback.durationMs)
                        },
                        dragFraction = dragFraction,
                        onDragChange = { dragFraction = it },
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

                    // Calidad de audio (toca para ver el detalle)

                    if (qualityLabel != null) {

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(DarkGlassFill)
                                    .border(1.dp, GlassBorder, CircleShape)
                                    .clickable {
                                        tick()
                                        showQuality = true
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GraphicEq,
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
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Controles principales

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {

                        GlassCircleButton(
                            icon = Icons.Filled.SkipPrevious,
                            contentDescription = "Anterior",
                            onClick = {
                                tick()
                                onPrevious()
                            },
                            size = 68.dp,
                            iconSize = 30.dp
                        )

                        GlassPill(
                            modifier = Modifier
                                .weight(1f)
                                .height(68.dp),
                            onClick = {
                                tick()
                                onTogglePlayPause()
                            }
                        ) {
                            Icon(
                                imageVector = if (playback.isPlaying) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )

                            Spacer(modifier = Modifier.width(10.dp))

                            Text(
                                text = if (playback.isPlaying) "Pause" else "Play",
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        GlassCircleButton(
                            icon = Icons.Filled.SkipNext,
                            contentDescription = "Siguiente",
                            onClick = {
                                tick()
                                onNext()
                            },
                            size = 68.dp,
                            iconSize = 30.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Aleatorio, volumen | video, repetir

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        GlassPill(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp),
                            onClick = {
                                tick()
                                onToggleShuffle()
                            }
                        ) {
                            IconWithDot(
                                icon = Icons.Filled.Shuffle,
                                contentDescription = "Aleatorio",
                                active = playback.shuffle
                            )
                        }

                        GlassPill(
                            modifier = Modifier
                                .weight(0.9f)
                                .height(60.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable {
                                        tick()

                                        // Muestra el control de volumen del sistema.
                                        context
                                            .getSystemService(android.media.AudioManager::class.java)
                                            ?.adjustStreamVolume(
                                                android.media.AudioManager.STREAM_MUSIC,
                                                android.media.AudioManager.ADJUST_SAME,
                                                android.media.AudioManager.FLAG_SHOW_UI
                                            )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VolumeUp,
                                    contentDescription = "Volumen",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(24.dp)
                                    .background(Color.White.copy(alpha = 0.25f))
                            )

                            // Cambio entre música y videoclip: todavía sin función.
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SmartDisplay,
                                    contentDescription = "Video",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        GlassPill(
                            modifier = Modifier
                                .weight(1f)
                                .height(60.dp),
                            onClick = {
                                tick()
                                onCycleRepeat()
                            }
                        ) {
                            IconWithDot(
                                icon = if (
                                    playback.repeatMode == Player.REPEAT_MODE_ONE
                                ) {
                                    Icons.Filled.RepeatOne
                                } else {
                                    Icons.Filled.Repeat
                                },
                                contentDescription = "Repetir",
                                active = playback.repeatMode != Player.REPEAT_MODE_OFF
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }

        // ---- Hoja de calidad de audio ----

        val volumeText = remember(showQuality) { readVolumeText(context) }

        GlassSheet(
            visible = showQuality,
            onDismiss = { showQuality = false },
            title = "Calidad de audio",
            subtitle = volumeText,
            heightFraction = 0.74f
        ) {
            AudioQualityDetails(
                info = qualityInfo,
                fallbackLabel = qualityLabel
            )
        }

        // ---- Cola de reproducción ----

        GlassSheet(
            visible = showQueue,
            onDismiss = { showQueue = false },
            title = "Cola de reproducción",
            subtitle = if (queue.isEmpty()) null else "${queue.size} en la cola",
            heightFraction = 0.80f
        ) {
            QueueContent(
                queue = queue,
                onPlayItem = {
                    tick()
                    onPlayQueueItem(it)
                },
                onRemoveItem = {
                    tick()
                    onRemoveQueueItem(it)
                }
            )
        }

        // ---- Letra ----

        GlassSheet(
            visible = showLyrics,
            onDismiss = { showLyrics = false },
            title = "Letra",
            subtitle = "${playback.title} · ${playback.artist}",
            heightFraction = 0.88f
        ) {
            LyricsContent(
                state = lyricsState,
                positionMs = positionMs,
                onSeek = { ms ->
                    tick()
                    onSeek(ms)
                },
                onRetry = onRetryLyrics
            )
        }
    }
}