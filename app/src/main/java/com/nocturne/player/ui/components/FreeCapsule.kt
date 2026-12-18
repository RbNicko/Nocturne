package com.nocturne.player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.R
import com.nocturne.player.data.SettingsStore
import com.nocturne.player.ui.theme.Motion
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val COVER_DP = 50f
private const val PILL_HEIGHT_DP = 60f
private const val PILL_WIDTH_DP = 227f
private const val EDGE_MARGIN_DP = 10f
private const val TOP_START_DP = 56f
private const val CAPSULE_ALPHA_BOOST = 1.25f
private const val CONTROL_IDLE_MS = 2000L

private enum class CapsuleSide { LEFT, RIGHT }

@Composable
fun FreeCapsule(
    playback: PlaybackUiState,
    active: Boolean,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val collapsedPx = with(density) { PILL_HEIGHT_DP.dp.toPx() }
    val pillWidthPx = with(density) { PILL_WIDTH_DP.dp.toPx() }
    val coverPx = with(density) { COVER_DP.dp.toPx() }
    val marginPx = with(density) { EDGE_MARGIN_DP.dp.toPx() }
    val controlShiftPx = with(density) { 6.dp.toPx() }
    val statusTopPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
    }
    val topStartPx = statusTopPx + with(density) { TOP_START_DP.dp.toPx() }
    val bottomMarginPx = with(density) { 26.dp.toPx() }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val store = remember(context) { SettingsStore(context) }

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var side by remember { mutableStateOf(CapsuleSide.LEFT) }
    var dockX by remember { mutableFloatStateOf(0f) }
    var dockY by remember { mutableFloatStateOf(0f) }
    var placed by remember { mutableStateOf(false) }
    var entryPlayed by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var actionJob by remember { mutableStateOf<Job?>(null) }
    var idleJob by remember { mutableStateOf<Job?>(null) }

    val entry = remember { Animatable(0f) }
    val expand = remember { Animatable(0f) }
    val nowIn = remember { Animatable(0f) }
    val nowOut = remember { Animatable(0f) }
    val titleReveal = remember { Animatable(0f) }
    val titleOut = remember { Animatable(0f) }
    val artistReveal = remember { Animatable(0f) }
    val controlsReveal = remember { Animatable(0f) }
    val jelly = remember { Animatable(0f) }
    val splash = remember { Animatable(0f) }

    var nowVisible by remember { mutableStateOf(false) }
    var titleVisible by remember { mutableStateOf(false) }
    var artistVisible by remember { mutableStateOf(false) }
    var controlsMode by remember { mutableStateOf(false) }
    var textAreaWidthPx by remember { mutableFloatStateOf(0f) }

    val visibility by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = Motion.Emphasized),
        label = "freeCapsuleVisibility"
    )

    val width = rootSize.width.toFloat()
    val height = rootSize.height.toFloat()
    val minYPx = statusTopPx + with(density) { 8.dp.toPx() }
    val maxYPx = (height - collapsedPx - bottomMarginPx).coerceAtLeast(minYPx)

    LaunchedEffect(width, height) {
        if (!placed && width > 0f && height > 0f) {
            val maxX = (width - collapsedPx).coerceAtLeast(0f)
            if (store.hasFreeCapsulePosition()) {
                side = if (store.getFreeCapsuleSide() == "RIGHT") {
                    CapsuleSide.RIGHT
                } else {
                    CapsuleSide.LEFT
                }
                dockX = (store.getFreeCapsuleX() * maxX).coerceIn(0f, maxX)
                dockY = (store.getFreeCapsuleY() * height).coerceIn(minYPx, maxYPx)
            } else {
                dockX = marginPx
                dockY = topStartPx.coerceIn(minYPx, maxYPx)
            }
            placed = true
        }
    }

    val persistPosition: (Float, CapsuleSide) -> Unit = { x, targetSide ->
        val maxX = (width - collapsedPx).coerceAtLeast(1f)
        store.saveFreeCapsulePosition(
            xFraction = (x / maxX).coerceIn(0f, 1f),
            yFraction = (dockY / height).coerceIn(0f, 1f),
            side = if (targetSide == CapsuleSide.RIGHT) "RIGHT" else "LEFT"
        )
    }

    fun cancelIdle() {
        idleJob?.cancel()
        idleJob = null
    }

    // After the controls are idle: quick NOW PLAYING -> title -> artist -> close.
    suspend fun runShortSequence() {
        controlsMode = false
        controlsReveal.snapTo(0f)
        titleVisible = false
        titleReveal.snapTo(0f)
        titleOut.snapTo(0f)
        artistReveal.snapTo(0f)

        nowVisible = true
        nowIn.snapTo(0f)
        nowOut.snapTo(0f)
        nowIn.animateTo(1f, tween(durationMillis = 190, easing = Motion.Emphasized))
        nowOut.animateTo(1f, tween(durationMillis = 150, easing = Motion.Emphasized))
        nowVisible = false

        titleVisible = true
        titleReveal.snapTo(0f)
        titleOut.snapTo(0f)
        titleReveal.animateTo(1f, tween(durationMillis = 250, easing = Motion.Emphasized))
        titleOut.animateTo(1f, tween(durationMillis = 140, easing = Motion.Emphasized))
        titleVisible = false

        artistVisible = true
        artistReveal.snapTo(0f)
        artistReveal.animateTo(1f, tween(durationMillis = 230, easing = Motion.Emphasized))
        artistReveal.animateTo(0f, tween(durationMillis = 170, easing = Motion.Emphasized))
        artistVisible = false

        expand.animateTo(0f, tween(durationMillis = 260, easing = Motion.Emphasized))
        titleReveal.snapTo(0f)
        titleOut.snapTo(0f)
        artistReveal.snapTo(0f)
    }

    fun scheduleIdle() {
        idleJob?.cancel()
        idleJob = scope.launch {
            delay(CONTROL_IDLE_MS)
            actionJob?.cancel()
            actionJob = scope.launch { runShortSequence() }
        }
    }

    // Auto sequence on song start: NOW PLAYING -> title -> artist -> close (~3 s).
    suspend fun runNormalSequence() {
        controlsMode = false
        controlsReveal.snapTo(0f)
        titleVisible = false
        nowVisible = false
        artistVisible = false
        nowIn.snapTo(0f)
        nowOut.snapTo(0f)
        titleReveal.snapTo(0f)
        titleOut.snapTo(0f)
        artistReveal.snapTo(0f)

        if (!entryPlayed) {
            entryPlayed = true
            entry.snapTo(0f)
            expand.snapTo(0f)
            entry.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = Motion.Emphasized)
            )
            delay(40L)
        } else {
            if (entry.value < 1f) entry.snapTo(1f)
            expand.snapTo(0f)
        }

        expand.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 360, easing = Motion.Emphasized)
        )

        nowVisible = true
        nowIn.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 240, easing = Motion.Emphasized)
        )
        delay(450L)
        nowOut.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 200, easing = Motion.Emphasized)
        )
        nowVisible = false

        titleVisible = true
        titleReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (side == CapsuleSide.LEFT) 360 else 400,
                easing = Motion.Emphasized
            )
        )
        delay(350L)

        coroutineScope {
            launch {
                titleOut.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 220, easing = Motion.Emphasized)
                )
            }
            artistVisible = true
            artistReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = Motion.Emphasized)
            )
        }
        delay(450L)
        titleVisible = false
        artistReveal.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 200, easing = Motion.Emphasized)
        )
        artistVisible = false

        expand.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 300, easing = Motion.Emphasized)
        )
        titleReveal.snapTo(0f)
        titleOut.snapTo(0f)
        artistReveal.snapTo(0f)
    }

    // Tap on the collapsed capsule: title first, then playback controls.
    suspend fun openControlsSequence() {
        controlsMode = true
        nowVisible = false
        artistVisible = false
        titleVisible = true
        nowIn.snapTo(0f)
        nowOut.snapTo(0f)
        titleReveal.snapTo(0f)
        titleOut.snapTo(0f)
        artistReveal.snapTo(0f)
        controlsReveal.snapTo(0f)
        if (entry.value < 1f) entry.snapTo(1f)

        coroutineScope {
            launch {
                expand.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 300, easing = Motion.Emphasized)
                )
            }
            titleReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = Motion.Emphasized)
            )
        }
        delay(140L)
        controlsReveal.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 240, easing = Motion.Emphasized)
        )
        delay(60L)
        scheduleIdle()
    }

    LaunchedEffect(playback.mediaId) {
        if (playback.mediaId != null && !controlsMode) {
            cancelIdle()
            actionJob?.cancel()
            actionJob = scope.launch { runNormalSequence() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
    ) {
        if (width <= 0f || height <= 0f || !placed) return@Box

        val expandFraction = expand.value.coerceIn(0f, 1f)
        val currentWidthPx = collapsedPx + (pillWidthPx - collapsedPx) * expandFraction
        val currentWidthDp = with(density) { currentWidthPx.toDp() }
        val visualLeft = if (side == CapsuleSide.LEFT) {
            dockX
        } else {
            dockX - (currentWidthPx - collapsedPx)
        }
        val entryShift = if (entry.value < 1f) {
            val distance = width + coverPx
            val direction = if (side == CapsuleSide.LEFT) -1f else 1f
            direction * (1f - entry.value) * distance
        } else {
            0f
        }

        if (splash.value > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val t = splash.value
                if (t <= 0f || t >= 1f) return@Canvas
                val edgeX = if (side == CapsuleSide.LEFT) 0f else size.width
                val centerY = dockY + collapsedPx / 2f
                val maxRadius = 58.dp.toPx()
                val unit = 1.dp.toPx()
                for (index in 0..1) {
                    val local = ((t - index * 0.18f) / 0.82f).coerceIn(0f, 1f)
                    if (local <= 0f) continue
                    val radius = maxRadius * local
                    val alpha = (1f - local) * (1f - local) * 0.42f
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = radius,
                        center = Offset(edgeX, centerY),
                        style = Stroke(width = (0.8f + 2f * (1f - local)) * unit)
                    )
                }
                val inwards = if (side == CapsuleSide.LEFT) 1f else -1f
                for (index in -1..1) {
                    val dropletX = edgeX + inwards * (12f + 30f * t) * unit
                    val dropletY = centerY + index * (16f + 16f * t) * unit
                    val dropletRadius = (2.6f * (1f - t)).coerceAtLeast(0f) * unit
                    if (dropletRadius > 0f) {
                        drawCircle(
                            color = Color(0xFFBFD9FF).copy(alpha = 0.55f * (1f - t)),
                            radius = dropletRadius,
                            center = Offset(dropletX, dropletY)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (visualLeft + entryShift).roundToInt(),
                        dockY.roundToInt()
                    )
                }
                .graphicsLayer {
                    alpha = visibility
                    val scale = 0.9f + 0.1f * visibility
                    scaleX = scale
                    scaleY = scale
                    if (jelly.value > 0f) {
                        transformOrigin = TransformOrigin(
                            if (side == CapsuleSide.LEFT) 0.16f else 0.84f,
                            0.5f
                        )
                        scaleX *= 1f + 0.14f * jelly.value
                        scaleY *= 1f - 0.10f * jelly.value
                    }
                }
                .pointerInput(active, rootSize) {
                    if (!active) return@pointerInput
                    detectDragGestures(
                        onDragStart = {
                            settleJob?.cancel()
                            settleJob = null
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val maxX = (width - collapsedPx).coerceAtLeast(0f)
                            dockX = (dockX + dragAmount.x).coerceIn(0f, maxX)
                            dockY = (dockY + dragAmount.y).coerceIn(minYPx, maxYPx)
                        },
                        onDragEnd = {
                            settleToEdge(
                                scope = scope,
                                dockX = dockX,
                                width = width,
                                collapsedPx = collapsedPx,
                                marginPx = marginPx,
                                currentSide = side,
                                onSideChange = { side = it },
                                onDockXChange = { dockX = it },
                                onJobChange = { settleJob = it },
                                onPositionPersist = persistPosition,
                                jelly = jelly,
                                splash = splash
                            )
                        },
                        onDragCancel = {
                            settleToEdge(
                                scope = scope,
                                dockX = dockX,
                                width = width,
                                collapsedPx = collapsedPx,
                                marginPx = marginPx,
                                currentSide = side,
                                onSideChange = { side = it },
                                onDockXChange = { dockX = it },
                                onJobChange = { settleJob = it },
                                onPositionPersist = persistPosition,
                                jelly = jelly,
                                splash = splash
                            )
                        }
                    )
                }
                .clickable(
                    interactionSource = null,
                    indication = null,
                    enabled = active,
                    role = Role.Button,
                    onClick = {
                        if (
                            controlsMode ||
                            expand.value > 0.05f ||
                            titleVisible ||
                            nowVisible ||
                            artistVisible
                        ) {
                            onOpenPlayer()
                        } else {
                            cancelIdle()
                            actionJob?.cancel()
                            actionJob = scope.launch { openControlsSequence() }
                        }
                    }
                )
        ) {
            val shape = skinShape((PILL_HEIGHT_DP / 2f).dp)
            Box(
                modifier = Modifier
                    .width(currentWidthDp)
                    .height(PILL_HEIGHT_DP.dp)
                    .liquidGlassSurface(shape, alphaBoost = CAPSULE_ALPHA_BOOST)
                    .skinPanel(shape)
            ) {
                Box(
                    modifier = Modifier
                        .align(
                            if (side == CapsuleSide.LEFT) Alignment.CenterStart
                            else Alignment.CenterEnd
                        )
                        .size(PILL_HEIGHT_DP.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = playback.artworkUri,
                        transitionSpec = {
                            (fadeIn(
                                tween(durationMillis = 360, easing = Motion.Emphasized)
                            ) + scaleIn(
                                initialScale = 0.82f,
                                animationSpec = tween(durationMillis = 360, easing = Motion.Emphasized)
                            )) togetherWith (fadeOut(
                                tween(durationMillis = 240, easing = Motion.Emphasized)
                            ) + scaleOut(
                                targetScale = 1.1f,
                                animationSpec = tween(durationMillis = 240, easing = Motion.Emphasized)
                            ))
                        },
                        contentAlignment = Alignment.Center,
                        label = "freeCapsuleCover",
                        modifier = Modifier.size(PILL_HEIGHT_DP.dp)
                    ) { artworkUri ->
                        RotatingCover(
                            artworkUri = artworkUri,
                            isPlaying = playback.isPlaying,
                            modifier = Modifier.size(COVER_DP.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(
                            if (side == CapsuleSide.LEFT) Alignment.CenterStart
                            else Alignment.CenterEnd
                        )
                        .padding(
                            start = if (side == CapsuleSide.LEFT) (PILL_HEIGHT_DP + 2f).dp else 14.dp,
                            end = if (side == CapsuleSide.LEFT) 14.dp else (PILL_HEIGHT_DP + 2f).dp
                        )
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .clipToBounds()
                        .onSizeChanged { textAreaWidthPx = it.width.toFloat() }
                ) {
                    if (controlsMode) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (titleVisible) {
                                Text(
                                    text = playback.title,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.graphicsLayer {
                                        alpha = titleReveal.value.coerceIn(0f, 1f)
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = controlsReveal.value.coerceIn(0f, 1f)
                                        translationY = controlShiftPx *
                                            (1f - controlsReveal.value)
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CapsuleControlButton(
                                    icon = Icons.Filled.SkipPrevious,
                                    contentDescription = stringResource(R.string.player_previous),
                                    onClick = {
                                        onPreviousTrack()
                                        scheduleIdle()
                                    }
                                )

                                CapsuleControlButton(
                                    icon = if (playback.isPlaying) {
                                        Icons.Filled.Pause
                                    } else {
                                        Icons.Filled.PlayArrow
                                    },
                                    contentDescription = stringResource(
                                        if (playback.isPlaying) R.string.player_pause
                                        else R.string.player_play
                                    ),
                                    onClick = {
                                        onTogglePlayPause()
                                        scheduleIdle()
                                    }
                                )

                                CapsuleControlButton(
                                    icon = Icons.Filled.SkipNext,
                                    contentDescription = stringResource(R.string.player_next),
                                    onClick = {
                                        onNextTrack()
                                        scheduleIdle()
                                    }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val areaWidth = textAreaWidthPx
                            val startShift = if (side == CapsuleSide.LEFT) {
                                -areaWidth
                            } else {
                                areaWidth
                            }

                            if (nowVisible) {
                                val inFraction = nowIn.value
                                val outFraction = nowOut.value
                                val vertical = with(density) { 18.dp.toPx() }
                                val horizontal = with(density) { 16.dp.toPx() }
                                val direction = if (side == CapsuleSide.LEFT) 1f else -1f
                                Text(
                                    text = "NOW PLAYING",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.6.sp,
                                    maxLines = 1,
                                    modifier = Modifier.graphicsLayer {
                                        translationY = (1f - inFraction) * vertical - outFraction * vertical
                                        translationX = direction * (1f - inFraction) * horizontal
                                        alpha = (inFraction.coerceIn(0f, 1f)) *
                                            (1f - outFraction).coerceIn(0f, 1f)
                                    }
                                )
                            }

                            if (titleVisible) {
                                val progress = titleReveal.value.coerceIn(0f, 1f)
                                val outProgress = titleOut.value.coerceIn(0f, 1f)
                                Text(
                                    text = playback.title,
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.graphicsLayer {
                                        translationX = startShift * (1f - progress)
                                        alpha = progress * (1f - outProgress)
                                    }
                                )
                            }

                            if (artistVisible) {
                                val progress = artistReveal.value.coerceIn(0f, 1f)
                                Text(
                                    text = playback.artist,
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.graphicsLayer {
                                        translationX = startShift * (1f - progress)
                                        alpha = progress
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapsuleControlButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = skinIcon(icon),
            contentDescription = contentDescription,
            tint = TextPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun settleToEdge(
    scope: kotlinx.coroutines.CoroutineScope,
    dockX: Float,
    width: Float,
    collapsedPx: Float,
    marginPx: Float,
    currentSide: CapsuleSide,
    onSideChange: (CapsuleSide) -> Unit,
    onDockXChange: (Float) -> Unit,
    onJobChange: (Job?) -> Unit,
    onPositionPersist: (Float, CapsuleSide) -> Unit,
    jelly: Animatable<Float, *>,
    splash: Animatable<Float, *>
) {
    val centerX = dockX + collapsedPx / 2f
    val targetSide = if (centerX < width / 2f) CapsuleSide.LEFT else CapsuleSide.RIGHT
    if (targetSide != currentSide) onSideChange(targetSide)
    val targetX = if (targetSide == CapsuleSide.LEFT) {
        marginPx
    } else {
        width - marginPx - collapsedPx
    }
    val job = scope.launch {
        if (dockX != targetX) {
            animate(
                initialValue = dockX,
                targetValue = targetX,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { value, _ -> onDockXChange(value) }
        }
        onDockXChange(targetX)
        onPositionPersist(targetX, targetSide)
        launch {
            jelly.snapTo(1f)
            jelly.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioHighBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            splash.snapTo(0f)
            splash.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = LinearEasing)
            )
            splash.snapTo(0f)
        }
    }
    onJobChange(job)
}
