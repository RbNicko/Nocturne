package com.nocturne.player.ui.screens

import com.nocturne.player.ui.theme.*
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.data.MotionArtworkEntity
import com.nocturne.player.ui.components.rememberArtworkImage
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.components.LyricsOverlay
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationMode
import java.io.File
import com.nocturne.player.ui.components.MotionArtworkGif
import androidx.compose.runtime.mutableStateOf
import com.nocturne.player.ui.components.MotionArtworkVideo
import com.nocturne.player.ui.components.MotionArtworkHlsVideo
import com.nocturne.player.data.artwork.MotionArtworkHlsState

internal val GlassFill: Color
    get() = skinGlassFill

internal val GlassBorder: Color
    get() = skinPanelBorder

internal val DarkGlassFill: Color
    get() = skinDarkGlassFill

@Composable
internal fun GlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    fill: Color = GlassFill,
    tint: Color = Color.White
) {
    val shape = skinCircleShape()
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(fill)
            .border(skinBorderWidth, GlassBorder, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
internal fun GlassPill(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    val shape = skinCircleShape()
    Row(
        modifier = modifier
            .clip(shape)
            .background(GlassFill)
            .border(skinBorderWidth, GlassBorder, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content
    )
}

@Composable
internal fun IconWithDot(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean
) {
    Box(
        modifier = Modifier.fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )

        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 7.dp)
                    .size(if (isPixelSkin) 6.dp else 4.dp)
                    .clip(skinCircleShape())
                    .background(Color.White)
            )
        }
    }
}

@Composable
internal fun SeekBar(
    progress: () -> Float,
    dragFraction: Float?,
    onDragChange: (Float?) -> Unit,
    onSeek: (Float) -> Unit,
    color: Color,
    waveColors: List<Color>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnDragChange by rememberUpdatedState(onDragChange)
    val currentDrag by rememberUpdatedState(dragFraction)
    var time by remember { mutableFloatStateOf(0f) }
    val pixelSkin = isPixelSkin

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            var last = withFrameNanos { it }

            while (true) {
                val now = withFrameNanos { it }
                time += (now - last) / 1_000_000_000f
                last = now
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    currentOnSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        currentOnDragChange(
                            (offset.x / size.width).coerceIn(0f, 1f)
                        )
                    },
                    onDragEnd = {
                        currentDrag?.let { currentOnSeek(it) }
                        currentOnDragChange(null)
                    },
                    onDragCancel = {
                        currentOnDragChange(null)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        currentOnDragChange(
                            (change.position.x / size.width).coerceIn(0f, 1f)
                        )
                    }
                )
            }
            .drawBehind {
                val fraction = (dragFraction ?: progress()).coerceIn(0f, 1f)

                if (pixelSkin) {
                    drawPixelSeekBar(
                        fraction = fraction,
                        color = color,
                        colors = waveColors,
                        time = time
                    )
                } else {
                    val trackHeight = 4.dp.toPx()
                    val thumbRadius = 9.dp.toPx()

                    val centerY = size.height - 14.dp.toPx()

                    val centerX = thumbRadius + fraction *
                        (size.width - thumbRadius * 2f)

                    val corner = CornerRadius(trackHeight / 2f)

                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(0f, centerY - trackHeight / 2f),
                        size = Size(size.width, trackHeight),
                        cornerRadius = corner
                    )

                    drawWaves(
                        startX = 0f,
                        endX = centerX,
                        baselineY = centerY,
                        time = time,
                        colors = waveColors
                    )

                    drawRoundRect(
                        color = color,
                        topLeft = Offset(0f, centerY - trackHeight / 2f),
                        size = Size(centerX, trackHeight),
                        cornerRadius = corner
                    )

                    drawCircle(
                        color = color,
                        radius = thumbRadius,
                        center = Offset(centerX, centerY)
                    )
                }
            }
    )
}
private val WAVE_SPEEDS = floatArrayOf(1.0f, -0.7f, 1.4f)
private val WAVE_LENGTHS_DP = floatArrayOf(72f, 104f, 54f)
private val WAVE_BREATH_RATES = floatArrayOf(0.7f, 1.1f, 0.45f)
private val WAVE_STRENGTH = floatArrayOf(1.0f, 0.75f, 0.55f)

private fun DrawScope.drawWaves(
    startX: Float,
    endX: Float,
    baselineY: Float,
    time: Float,
    colors: List<Color>
) {
    val length = endX - startX

    if (length < 28.dp.toPx() || colors.isEmpty()) return

    val segments = (length / 4.dp.toPx()).toInt().coerceAtLeast(8)

    val growth = (length / 160.dp.toPx()).coerceIn(0.25f, 1f)

    val twoPi = (2.0 * PI).toFloat()

    colors.take(3).forEachIndexed { index, color ->

        val breathe = 0.6f + 0.4f * sin(
            time * WAVE_BREATH_RATES[index] * 2f + index * 2.1f
        )

        val amplitude = 15.dp.toPx() * WAVE_STRENGTH[index] * breathe * growth
        val waveLength = WAVE_LENGTHS_DP[index].dp.toPx()

        val path = Path()

        for (segment in 0..segments) {
            val f = segment / segments.toFloat()
            val x = startX + f * length

            val envelope = sin(PI.toFloat() * f)

            val phase = (x - startX) / waveLength * twoPi +
                time * WAVE_SPEEDS[index] * 2.4f + index * 1.3f

            val y = baselineY - amplitude * envelope * (0.5f + 0.5f * sin(phase))

            if (segment == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = color.copy(alpha = 0.9f),
            style = Stroke(
                width = 1.6.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

private fun DrawScope.drawPixelSeekBar(
    fraction: Float,
    color: Color,
    colors: List<Color>,
    time: Float
) {
    val trackHeight = 8.dp.toPx()
    val block = 4.dp.toPx()
    val gap = 1.dp.toPx()
    val inset = 6.dp.toPx()
    val centerY = size.height - 14.dp.toPx()
    val usableWidth = (size.width - inset * 2f).coerceAtLeast(1f)
    val centerX = inset + fraction * usableWidth
    val trackTop = centerY - trackHeight / 2f

    val step = 6.dp.toPx()
    val quantizedTime = (time * 6f).toInt() / 6f
    var x = inset
    var index = 0

    if (colors.isNotEmpty()) {
        while (x + step <= centerX && index < 80) {
            val a = sin(index * 1.31f + quantizedTime * 3.1f)
            val b = sin(index * 0.73f - quantizedTime * 2.3f + 1.4f)
            val level = ((a + b + 2f) / 4f).coerceIn(0f, 1f)
            val blocks = (level * 4f).roundToInt().coerceIn(0, 4)

            for (slot in 0 until blocks) {
                drawRect(
                    color = colors[(index + slot) % colors.size].copy(alpha = 0.92f),
                    topLeft = Offset(
                        x,
                        trackTop - (slot + 1) * (block + gap)
                    ),
                    size = Size(step - gap, block)
                )
            }

            x += step
            index++
        }
    }

    drawRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(inset, trackTop),
        size = Size(usableWidth, trackHeight)
    )
    drawRect(
        color = Color.White.copy(alpha = 0.30f),
        topLeft = Offset(inset, trackTop),
        size = Size(usableWidth, trackHeight),
        style = Stroke(width = 1.dp.toPx())
    )
    drawRect(
        color = color,
        topLeft = Offset(inset, trackTop),
        size = Size((centerX - inset).coerceAtLeast(0f), trackHeight)
    )

    val thumbSize = 16.dp.toPx()
    val thumbTopLeft = Offset(
        centerX - thumbSize / 2f,
        centerY - thumbSize / 2f
    )
    drawRect(
        color = Color.Black.copy(alpha = 0.65f),
        topLeft = Offset(
            thumbTopLeft.x - 2.dp.toPx(),
            thumbTopLeft.y - 2.dp.toPx()
        ),
        size = Size(thumbSize + 4.dp.toPx(), thumbSize + 4.dp.toPx())
    )
    drawRect(
        color = color,
        topLeft = thumbTopLeft,
        size = Size(thumbSize, thumbSize)
    )
    drawRect(
        color = Color.White.copy(alpha = 0.90f),
        topLeft = thumbTopLeft,
        size = Size(thumbSize, thumbSize),
        style = Stroke(width = 1.5.dp.toPx())
    )
}

@Composable
internal fun TimeLabels(
    positionMs: () -> Long,
    durationMs: Long,
    dragFraction: Float?,
    modifier: Modifier = Modifier
) {
    val shownMs = if (dragFraction != null) {
        (dragFraction * durationMs).toLong()
    } else {
        positionMs()
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatTime(shownMs),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )

        Text(
            text = "-" + formatTime((durationMs - shownMs).coerceAtLeast(0L)),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

internal fun fractionOf(positionMs: Long, durationMs: Long): Float =
    if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

internal fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L

    return "$minutes:${seconds.toString().padStart(2, '0')}"
}


@Composable
internal fun CoverLayer(
    artworkUri: Uri?,
    motionArtwork: MotionArtworkEntity?,
    motionArtworkHlsState: MotionArtworkHlsState,
    fallbackColor: Color
) {
    val small = rememberArtworkImage(artworkUri, 192)
    val full = rememberArtworkImage(artworkUri, 1600, fullQuality = true)
    val currentImage = full ?: small

    var lastValidImage by remember {
        mutableStateOf<ImageBitmap?>(null)
    }

    LaunchedEffect(currentImage) {
        if (currentImage != null) {
            lastValidImage = currentImage
        }
    }

    val image = currentImage ?: lastValidImage

        val motionFile = remember(motionArtwork?.filePath) {
        motionArtwork
            ?.takeIf { it.format == "GIF" || it.format == "VIDEO" }
            ?.let { File(it.filePath) }
            ?.takeIf { it.exists() && it.length() > 0L }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(fallbackColor),
        contentAlignment = Alignment.Center
    ) {

        if (image != null) {
            CoverBackdrop(
                image = image,
                modifier = Modifier.fillMaxSize()
            )
when (val hlsState = motionArtworkHlsState) {

    is MotionArtworkHlsState.Ready -> {
        MotionArtworkHlsVideo(
            playlistUrl = hlsState.playlistUrl,
            streamKeys = hlsState.streamKeys,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.66f)
                .align(Alignment.TopCenter)
        )
    }

    MotionArtworkHlsState.Loading -> {
    }

    MotionArtworkHlsState.Idle,
    MotionArtworkHlsState.Unavailable,
    is MotionArtworkHlsState.Failed -> {

        if (motionFile != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
            ) {
                when (motionArtwork?.format) {
                    "GIF" -> {
                        MotionArtworkGif(
                            filePath = motionFile.absolutePath,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.66f)
                                .align(Alignment.TopCenter)
                        )
                    }

                    "VIDEO" -> {
                        MotionArtworkVideo(
                            filePath = motionFile.absolutePath,
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.66f)
                                .align(Alignment.TopCenter)
                        )
                    }
                }
            }
        }
    }
}
        } else {
            Icon(
                imageVector = skinIcon(Icons.Filled.MusicNote),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.size(120.dp)
            )
        }

        if (small != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()

                        drawRect(
                            brush = Brush.verticalGradient(
                                0.50f to Color.Transparent,
                                0.74f to Color.Black,
                                1.00f to Color.Black
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
            ) {
                CoverBackdrop(
                    image = small,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(40.dp)
                )
            }
        }
    }
}


@Composable
internal fun CoverBackdrop(
    image: ImageBitmap,
    modifier: Modifier = Modifier,
    coverHeightFraction: Float = 0.66f
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val coverHeight = size.height * coverHeightFraction

        val scale = max(
            width / image.width,
            coverHeight / image.height
        )

        val dstWidth = (image.width * scale).roundToInt()
        val dstHeight = (image.height * scale).roundToInt()

        val dstOffset = IntOffset(
            x = ((width - dstWidth) / 2f).roundToInt(),
            y = ((coverHeight - dstHeight) / 2f).roundToInt()
        )

        val srcSize = IntSize(image.width, image.height)
        val dstSize = IntSize(dstWidth, dstHeight)

        clipRect(0f, 0f, width, coverHeight) {
            drawImage(
                image = image,
                srcSize = srcSize,
                dstOffset = dstOffset,
                dstSize = dstSize,
                filterQuality = FilterQuality.High
            )
        }

        withTransform({
            scale(
                scaleX = 1f,
                scaleY = -1f,
                pivot = Offset(width / 2f, coverHeight)
            )
        }) {
            clipRect(0f, 0f, width, coverHeight) {
                drawImage(
                    image = image,
                    srcSize = srcSize,
                    dstOffset = dstOffset,
                    dstSize = dstSize,
                    filterQuality = FilterQuality.High
                )
            }
        }
    }
}

@Composable
internal fun TitleText(
    text: String,
    modifier: Modifier = Modifier,
    ellipsize: Boolean = false
) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false,
        overflow = if (ellipsize) TextOverflow.Ellipsis else TextOverflow.Clip,
        modifier = modifier
    )
}

@Composable
internal fun MarqueeTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val gapPx = with(density) { 48.dp.toPx() }
    val speedPxPerSecond = with(density) { 45.dp.toPx() }

    var containerWidth by remember { mutableIntStateOf(0) }
    var fullWidth by remember(text) { mutableIntStateOf(0) }
    var scrolling by remember(text) { mutableStateOf(false) }
    val offsetPx = remember(text) { Animatable(0f) }

    val overflowing = containerWidth > 0 && fullWidth > containerWidth

    LaunchedEffect(text, overflowing) {
        scrolling = false
        offsetPx.snapTo(0f)

        if (!overflowing) return@LaunchedEffect

        while (true) {
            delay(2500)

            offsetPx.snapTo(0f)
            scrolling = true

            val distance = fullWidth + gapPx

            offsetPx.animateTo(
                targetValue = distance,
                animationSpec = tween(
                    durationMillis = (distance / speedPxPerSecond * 1000f).toInt(),
                    easing = LinearEasing
                )
            )

            scrolling = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .onSizeChanged { containerWidth = it.width }
    ) {

        TitleText(
            text = text,
            modifier = Modifier
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .alpha(0f)
                .onSizeChanged { fullWidth = it.width }
        )

        if (overflowing && scrolling) {

            Row(
                modifier = Modifier
                    .wrapContentWidth(Alignment.Start, unbounded = true)
                    .offset { IntOffset(-offsetPx.value.roundToInt(), 0) }
            ) {
                TitleText(text = text)

                Spacer(modifier = Modifier.width(with(density) { gapPx.toDp() }))

                TitleText(text = text)
            }

        } else {

            TitleText(text = text, ellipsize = true)
        }
    }
}

@Composable
internal fun CompactLyricsLayer(
    visible: Boolean,
    state: LyricsUiState,
    lyricsAnimationSettings: LyricsAnimationSettings,
    positionMs: () -> Long,
    onSeek: (Long) -> Unit,
    seekRevision: Int,
    isPlaying: Boolean,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    topExtensionPx: Int,
    modifier: Modifier = Modifier
){
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        LyricsOverlay(
            activeLineOffsetFraction = 0.15f,
            topExtensionPx = topExtensionPx,
            state = state,
            positionMs = positionMs,
            onSeek = onSeek,
            seekRevision = seekRevision,
            isPlaying = isPlaying,
            onRetry = onRetry,
            onDismiss = onDismiss,
            lyricsAnimationSettings = lyricsAnimationSettings,
            animationMode = LyricsAnimationMode.COMPACT,
            modifier = Modifier.fillMaxSize()
        )
    }
}