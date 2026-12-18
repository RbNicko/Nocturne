package com.nocturne.player.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.R
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.Motion
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private const val COMPACT_HEIGHT_DP = 60f
private const val EXTENDED_HEIGHT_DP = 226f
private const val MINI_PLAYER_ALPHA_BOOST = 1.25f

private fun formatTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0L) / 1000L
    return String.format(
        Locale.US,
        "%02d:%02d",
        totalSeconds / 60L,
        totalSeconds % 60L
    )
}

@Composable
fun MorphingMiniPlayer(
    playback: PlaybackUiState,
    miniPlayerEffect: String,
    positionMs: () -> Long,
    expanded: Boolean,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onSeek: (Long) -> Unit,
    onCoverBoundsChanged: (androidx.compose.ui.geometry.Rect) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = expanded, onBack = onCollapse)

    val density = LocalDensity.current
    val dismissThreshold = with(density) { 56.dp.toPx() }
    val swipeUpThreshold = with(density) { 36.dp.toPx() }
    val dragThreshold = with(density) { 80.dp.toPx() }
    val maxDragDistance = with(density) { 120.dp.toPx() }
    val detailsShiftPx = with(density) { 14.dp.toPx() }

    val expansion by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (expanded) 320 else 280,
            easing = Motion.Emphasized
        ),
        label = "miniPlayerExpansion"
    )

    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragDown by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()

    fun settleDragDown() {
        scope.launch {
            animate(
                initialValue = dragDown,
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ -> dragDown = value }
        }
    }

    val artworkColor = rememberArtworkColor(playback.artworkUri, fallback = Color.White)
    val accentColor = rememberArtworkColor(playback.artworkUri, fallback = Accent)

    val cornerDp = 30f + (26f - 30f) * expansion
    val shape = skinShape(cornerDp.dp)
    val cardHeight = (COMPACT_HEIGHT_DP + (EXTENDED_HEIGHT_DP - COMPACT_HEIGHT_DP) * expansion).dp
    val horizontalPadding = (22f - 8f * expansion).dp

    val coverSize = (48f + 8f * expansion).dp
    val titleSize = (14f + 1f * expansion).sp
    val headerStart = (6f + 10f * expansion).dp
    val headerEnd = (10f + 6f * expansion).dp
    val headerTop = (6f + 8f * expansion).dp
    val headerBottom = (6f + 10f * expansion).dp
    val headerSpacing = (12f + 2f * expansion).dp

    val compactAlpha = (1f - expansion * 2.2f).coerceIn(0f, 1f)
    val extendedAlpha = ((expansion - 0.25f) / 0.75f).coerceIn(0f, 1f)
    val detailsProgress = ((expansion - 0.35f) / 0.65f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .offset { IntOffset(dragOffsetX.roundToInt(), 0) }
            .graphicsLayer {
                translationY = dragDown
            }
            .pointerInput(expanded) {
                var totalX = 0f
                var totalY = 0f

                detectDragGestures(
                    onDragStart = {
                        totalX = 0f
                        totalY = 0f
                    },
                    onDrag = { change, dragAmount ->
                        totalX += dragAmount.x
                        totalY += dragAmount.y

                        if (expanded) {
                            if (totalY > 0f && abs(totalY) >= abs(totalX)) {
                                change.consume()
                                dragDown = (dragDown + dragAmount.y).coerceAtLeast(0f)
                            }
                        } else if (abs(totalX) > abs(totalY)) {
                            change.consume()
                            dragOffsetX = (dragOffsetX + dragAmount.x)
                                .coerceIn(-maxDragDistance, maxDragDistance)
                        }
                    },
                    onDragEnd = {
                        if (expanded) {
                            if (dragDown > dismissThreshold) onCollapse()
                            settleDragDown()
                        } else {
                            if (
                                totalY < -swipeUpThreshold &&
                                abs(totalY) > abs(totalX)
                            ) {
                                onExpand()
                            } else {
                                val distance = dragOffsetX
                                when {
                                    distance <= -dragThreshold -> onNextTrack()
                                    distance >= dragThreshold -> onPreviousTrack()
                                }
                            }
                            scope.launch {
                                animate(
                                    initialValue = dragOffsetX,
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                ) { value, _ -> dragOffsetX = value }
                            }
                        }
                    },
                    onDragCancel = {
                        if (expanded) {
                            settleDragDown()
                        } else {
                            scope.launch {
                                animate(
                                    initialValue = dragOffsetX,
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                ) { value, _ -> dragOffsetX = value }
                            }
                        }
                    }
                )
            }
            .clickable(
                enabled = !expanded && expansion < 0.5f,
                onClick = onOpenPlayer
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .liquidGlassSurface(shape, alphaBoost = MINI_PLAYER_ALPHA_BOOST)
                .skinPanel(shape)
        ) {
            MiniPlayerEffect(
                effect = miniPlayerEffectTypeOf(miniPlayerEffect),
                isPlaying = playback.isPlaying,
                color = artworkColor,
                modifier = Modifier.matchParentSize()
            )

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = headerStart,
                            end = headerEnd,
                            top = headerTop,
                            bottom = headerBottom
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RotatingCover(
                        artworkUri = playback.artworkUri,
                        isPlaying = playback.isPlaying,
                        modifier = Modifier
                            .size(coverSize)
                            .onGloballyPositioned {
                                onCoverBoundsChanged(it.boundsInRoot())
                            }
                    )

                    Spacer(modifier = Modifier.width(headerSpacing))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = playback.title,
                            color = TextPrimary,
                            fontSize = titleSize,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Box {
                            if (compactAlpha > 0f) {
                                Text(
                                    text = playback.artist,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.graphicsLayer { alpha = compactAlpha }
                                )
                            }

                            if (extendedAlpha > 0f) {
                                val albumText = if (playback.album.isNotBlank()) {
                                    "${playback.artist} • ${playback.album}"
                                } else {
                                    playback.artist
                                }
                                Text(
                                    text = albumText,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.graphicsLayer { alpha = extendedAlpha }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (compactAlpha > 0f) {
                            IconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.graphicsLayer { alpha = compactAlpha }
                            ) {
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

                        if (extendedAlpha > 0f) {
                            Icon(
                                imageVector = skinIcon(Icons.Filled.GraphicEq),
                                contentDescription = null,
                                tint = lerp(accentColor, Color.White, 0.25f),
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer { alpha = extendedAlpha }
                            )
                        }
                    }
                }

                if (detailsProgress > 0f) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = detailsProgress
                                translationY = (1f - detailsProgress) * detailsShiftPx
                            }
                            .padding(horizontal = 16.dp)
                    ) {
                        ExtendedProgressBar(
                            playback = playback,
                            positionMs = positionMs,
                            accentColor = accentColor,
                            onSeek = onSeek
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val position = positionMs().coerceIn(0L, playback.durationMs.coerceAtLeast(0L))
                        val remaining = (playback.durationMs - position).coerceAtLeast(0L)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp)
                        ) {
                            Text(
                                text = formatTime(position),
                                color = TextSecondary,
                                fontSize = 11.sp
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            Text(
                                text = "-${formatTime(remaining)}",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExtendedCircleButton(
                                icon = skinIcon(Icons.Filled.SkipPrevious),
                                contentDescription = stringResource(R.string.player_previous),
                                accentColor = accentColor,
                                size = 46.dp,
                                iconSize = 20.dp,
                                onClick = onPreviousTrack
                            )

                            Spacer(modifier = Modifier.width(20.dp))

                            ExtendedCircleButton(
                                icon = skinIcon(
                                    if (playback.isPlaying) Icons.Filled.Pause
                                    else Icons.Filled.PlayArrow
                                ),
                                contentDescription = stringResource(
                                    if (playback.isPlaying) R.string.action_pause
                                    else R.string.action_play
                                ),
                                accentColor = accentColor,
                                size = 58.dp,
                                iconSize = 26.dp,
                                onClick = onTogglePlayPause
                            )

                            Spacer(modifier = Modifier.width(20.dp))

                            ExtendedCircleButton(
                                icon = skinIcon(Icons.Filled.SkipNext),
                                contentDescription = stringResource(R.string.player_next),
                                accentColor = accentColor,
                                size = 46.dp,
                                iconSize = 20.dp,
                                onClick = onNextTrack
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ExtendedProgressBar(
    playback: PlaybackUiState,
    positionMs: () -> Long,
    accentColor: Color,
    onSeek: (Long) -> Unit
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val duration = playback.durationMs.coerceAtLeast(1L)

    fun seekToFraction(fraction: Float) {
        val f = fraction.coerceIn(0f, 1f)
        dragFraction = f
        onSeek((f * duration).toLong())
    }

    fun currentFraction(): Float {
        val dragged = dragFraction
        if (dragged != null) return dragged
        val dur = playback.durationMs
        if (dur <= 0L) return 0f
        return (positionMs().toFloat() / dur).coerceIn(0f, 1f)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(duration) {
                detectTapGestures { offset ->
                    seekToFraction(offset.x / size.width.coerceAtLeast(1).toFloat())
                    dragFraction = null
                }
            }
            .pointerInput(duration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        seekToFraction(offset.x / size.width.coerceAtLeast(1).toFloat())
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        seekToFraction(change.position.x / size.width.coerceAtLeast(1).toFloat())
                    },
                    onDragEnd = { dragFraction = null },
                    onDragCancel = { dragFraction = null }
                )
            }
    ) {
        val fraction = currentFraction()
        val trackHeight = 3.dp.toPx()
        val centerY = size.height / 2f
        val knobX = size.width * fraction
        val activeColor = lerp(accentColor, Color.White, 0.25f)

        drawLine(
            color = Color.White.copy(alpha = 0.18f),
            start = Offset(0f, centerY),
            end = Offset(size.width, centerY),
            strokeWidth = trackHeight,
            cap = StrokeCap.Round
        )

        if (knobX > 0f) {
            drawLine(
                color = activeColor,
                start = Offset(0f, centerY),
                end = Offset(knobX, centerY),
                strokeWidth = trackHeight,
                cap = StrokeCap.Round
            )
        }

        val humpEnd = (knobX - 9.dp.toPx()).coerceAtLeast(0f)
        val humpStart = (knobX - 38.dp.toPx()).coerceAtLeast(0f)
        val span = humpEnd - humpStart
        if (span > 4f) {
            val hump = Path()
            val steps = 20
            val amp = 5.dp.toPx()
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val x = humpStart + span * t
                val swell = sin(t * PI).toFloat()
                val y = centerY - swell * amp * (0.55f + 0.45f * swell)
                if (i == 0) hump.moveTo(x, y) else hump.lineTo(x, y)
            }
            drawPath(
                path = hump,
                color = activeColor.copy(alpha = 0.9f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }

        val knobRadius = 6.5.dp.toPx()
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.55f),
                    Color.Transparent
                ),
                center = Offset(knobX, centerY),
                radius = knobRadius * 3f
            ),
            radius = knobRadius * 3f,
            center = Offset(knobX, centerY)
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.85f),
            radius = knobRadius,
            center = Offset(knobX, centerY),
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = knobRadius - 1.5.dp.toPx(),
            center = Offset(knobX, centerY)
        )
    }
}

@Composable
private fun ExtendedCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    accentColor: Color,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Black.copy(alpha = 0.18f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        accentColor.copy(alpha = 0.55f),
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = lerp(accentColor, Color.White, 0.25f),
            modifier = Modifier.size(iconSize)
        )
    }
}
