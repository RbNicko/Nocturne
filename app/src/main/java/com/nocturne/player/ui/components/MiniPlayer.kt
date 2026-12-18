package com.nocturne.player.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.ui.theme.*
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import com.nocturne.player.R
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.spring

private const val DEGREES_PER_SECOND = 30f

@Composable
fun RotatingCover(
    artworkUri: Uri?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    var angle by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var last = withFrameNanos { it }

            while (true) {
                val now = withFrameNanos { it }

                angle = (angle + (now - last) / 1_000_000_000f *
                    DEGREES_PER_SECOND) % 360f

                last = now
            }
        }
    }

    AlbumArt(
        artworkUri = artworkUri,
        modifier = modifier
            .clip(CircleShape)
            .background(SurfaceDark)
            .graphicsLayer { rotationZ = angle },
        placeholder = {
            Icon(
                imageVector = skinIcon(Icons.Filled.MusicNote),
                contentDescription = null,
                tint = Accent
            )
        }
    )
}

@Composable
fun NowPlayingOrb(
    artworkUri: Uri?,
    isPlaying: Boolean,
    progress: () -> Float,
    onBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val ringColor = rememberArtworkColor(artworkUri)
    var pulse by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            pulse = 0f
            return@LaunchedEffect
        }

        var cycleStartNanos = 0L
        val cycleDurationNanos = 2_400_000_000L
        while (true) {
            withFrameNanos { frameNanos ->
                if (cycleStartNanos == 0L) cycleStartNanos = frameNanos
                val phase = ((frameNanos - cycleStartNanos) % cycleDurationNanos)
                    .toFloat() / cycleDurationNanos
                val risingAndFalling = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
                pulse = risingAndFalling * risingAndFalling * (3f - 2f * risingAndFalling)
            }
        }
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { onBoundsChanged(it.boundsInRoot()) }
            .graphicsLayer { clip = false }
            .drawBehind {
                val stroke = 3.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(
                    size.width - stroke,
                    size.height - stroke
                )

                drawArc(
                    color = ringColor.copy(alpha = 0.25f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke)
                )

               val progressFraction = progress().coerceIn(0f, 1f)

               drawArc(
                   color = ringColor.copy(alpha = 0.10f + pulse * 0.18f),
                   startAngle = -90f,
                   sweepAngle = 360f * progressFraction,
                   useCenter = false,
                   topLeft = Offset(inset, inset),
                   size = arcSize,
                   style = Stroke(width = stroke + pulse * 2.dp.toPx(), cap = StrokeCap.Round)
               )

                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                   sweepAngle = 360f * progressFraction,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

               val angleRadians = Math.toRadians((-90f + 360f * progressFraction).toDouble())
               val ringRadius = arcSize.width / 2f
               val sparkCenter = Offset(
                   x = size.width / 2f + cos(angleRadians).toFloat() * ringRadius,
                   y = size.height / 2f + sin(angleRadians).toFloat() * ringRadius
               )
               val sparkRadius = stroke * (0.62f + pulse * 0.18f)

               drawCircle(
                   color = ringColor.copy(alpha = 0.34f + pulse * 0.3f),
                   radius = sparkRadius * (2.1f + pulse * 0.45f),
                   center = sparkCenter
               )
               drawCircle(
                   color = ringColor,
                   radius = sparkRadius,
                   center = sparkCenter
               )
               drawCircle(
                   color = Color.White.copy(alpha = 0.88f + pulse * 0.12f),
                   radius = sparkRadius * 0.48f,
                   center = sparkCenter
               )
            }
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        RotatingCover(
            artworkUri = artworkUri,
            isPlaying = isPlaying,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun MiniPlayerBar(
    playback: PlaybackUiState,
    miniPlayerEffect: String,
    onTogglePlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onClick: () -> Unit,
    onCoverBoundsChanged: (Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val dragOffset = remember {
        Animatable(0f)
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val dragThreshold = with(density) { 80.dp.toPx() }
    val maxDragDistance = with(density) { 120.dp.toPx() }

    val artworkColor = rememberArtworkColor(
    artworkUri = playback.artworkUri,
    fallback = Color.White
)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset {
                IntOffset(
                    x = dragOffset.value.roundToInt(),
                    y = 0
                )
            }
            .pointerInput(onPreviousTrack, onNextTrack) {
                detectHorizontalDragGestures(
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()

                    scope.launch {
                        dragOffset.snapTo(
                            (dragOffset.value + dragAmount)
                                .coerceIn(-maxDragDistance, maxDragDistance)
                        )
                    }
                },
                    onDragEnd = {
                        val distance = dragOffset.value

                        when {
                            distance <= -dragThreshold -> onNextTrack()
                            distance >= dragThreshold -> onPreviousTrack()
                        }

                        scope.launch {
                            dragOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
            }
            .liquidGlassSurface(skinCircleShape())
            .skinPanel(skinCircleShape())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        MiniPlayerEffect(
            effect = when (miniPlayerEffect) {
                "WAVE" -> MiniPlayerEffectType.WAVE
                "GLOW_WAVE" -> MiniPlayerEffectType.GLOW_WAVE
                "PARTICLE_WAVE" -> MiniPlayerEffectType.PARTICLE_WAVE
                "RAIN" -> MiniPlayerEffectType.RAIN
                else -> MiniPlayerEffectType.NONE
            },
            isPlaying = playback.isPlaying,
            color = artworkColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 6.dp,
                    end = 10.dp,
                    top = 6.dp,
                    bottom = 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RotatingCover(
                artworkUri = playback.artworkUri,
                isPlaying = playback.isPlaying,
                modifier = Modifier
                    .size(48.dp)
                    .onGloballyPositioned {
                        onCoverBoundsChanged(it.boundsInRoot())
                    }
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = playback.title,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = playback.artist,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onTogglePlayPause) {
                Icon(
                    imageVector = if (playback.isPlaying) {
                        skinIcon(Icons.Filled.Pause)
                    } else {
                        skinIcon(Icons.Filled.PlayArrow)
                    },
                    contentDescription = if (playback.isPlaying) {
                        stringResource(R.string.action_pause)
                    } else {
                        stringResource(R.string.action_play)
                    },
                    tint = TextPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}