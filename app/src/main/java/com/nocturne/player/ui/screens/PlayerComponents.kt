package com.nocturne.player.ui.screens

import android.media.AudioManager
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.components.SmokeBackground
import com.nocturne.player.ui.components.rememberArtworkColor
import com.nocturne.player.ui.components.rememberArtworkPalette
import com.nocturne.player.ui.components.rememberArtworkImage
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

// Relleno y borde de los botones de "cristal".
internal val GlassFill = Color.White.copy(alpha = 0.10f)
internal val GlassBorder = Color.White.copy(alpha = 0.18f)
internal val DarkGlassFill = Color.Black.copy(alpha = 0.28f)

// ----------------------------------------------------------------------
// COMPONENTES
// ----------------------------------------------------------------------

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
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, GlassBorder, CircleShape)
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
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(GlassFill)
            .border(1.dp, GlassBorder, CircleShape)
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

// Icono con un puntito debajo cuando la función está activa.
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
            modifier = Modifier.size(24.dp)
        )

        if (active) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 9.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

/**
 * Barra de progreso: línea fina con un círculo que se puede arrastrar.
 * Encima hay hasta 3 ondas de colores (los de la portada) que nacen en el
 * inicio de la barra y siguen al círculo; cada una se mueve a su manera.
 * Las ondas se detienen cuando la música está en pausa.
 *
 * [progress] devuelve el avance (0..1); se lee al dibujar para no recomponer.
 */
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
    // Siempre se usan las versiones más recientes de las funciones, aunque
    // los gestos se hayan registrado antes (la duración cambia con cada canción).
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnDragChange by rememberUpdatedState(onDragChange)
    val currentDrag by rememberUpdatedState(dragFraction)

    // Reloj de las ondas: solo avanza mientras suena la música.
    var time by remember { mutableFloatStateOf(0f) }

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

                val trackHeight = 4.dp.toPx()
                val thumbRadius = 9.dp.toPx()

                // La línea queda abajo para dejar espacio a las ondas.
                val centerY = size.height - 14.dp.toPx()

                // El círculo nunca se sale de los extremos de la barra.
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
    )
}

// Parámetros propios de cada onda (hasta 3), para que se muevan distinto.
private val WAVE_SPEEDS = floatArrayOf(1.0f, -0.7f, 1.4f)
private val WAVE_LENGTHS_DP = floatArrayOf(72f, 104f, 54f)
private val WAVE_BREATH_RATES = floatArrayOf(0.7f, 1.1f, 0.45f)
private val WAVE_STRENGTH = floatArrayOf(1.0f, 0.75f, 0.55f)

// Dibuja las ondas entre [startX] y [endX], por encima de la línea.
// Valen cero en los dos extremos, así nacen del inicio y terminan en el círculo.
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

    // Las ondas crecen a medida que la canción avanza.
    val growth = (length / 160.dp.toPx()).coerceIn(0.25f, 1f)

    val twoPi = (2.0 * PI).toFloat()

    colors.take(3).forEachIndexed { index, color ->

        // La amplitud "respira" a su propio ritmo.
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

// Tiempo transcurrido a la izquierda y tiempo restante a la derecha.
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

/**
 * Una portada con su capa difuminada.
 *
 * Primero se muestra la versión pequeña (ya en memoria) y, cuando termina
 * de cargar, se reemplaza por la original en alta calidad.
 */
@Composable
internal fun CoverLayer(
    artworkUri: Uri?,
    fallbackColor: Color
) {
    val small = rememberArtworkImage(artworkUri, 192)
    val full = rememberArtworkImage(artworkUri, 1600, fullQuality = true)
    val image = full ?: small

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
        } else {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.25f),
                modifier = Modifier.size(120.dp)
            )
        }

        // Capa difuminada que aparece poco a poco hacia abajo.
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

/**
 * Dibuja la portada ampliada (sin deformarla) hasta cubrir el ancho de la
 * pantalla y la zona de la portada, recortando lo que sobre. Por debajo,
 * la propia imagen se refleja: ahí queda oculta bajo el desenfoque, el tinte
 * y el humo.
 *
 * (Es el punto donde más adelante se podrá reemplazar la imagen estática
 * por un arte animado o canvas.)
 */
@Composable
internal fun CoverBackdrop(
    image: ImageBitmap,
    modifier: Modifier = Modifier,
    // Qué parte de la pantalla (de arriba hacia abajo) ocupa la portada.
    coverHeightFraction: Float = 0.66f
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val coverHeight = size.height * coverHeightFraction

        // Ampliación "cubrir": llena el ancho y la zona de la portada.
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

        // Portada.
        clipRect(0f, 0f, width, coverHeight) {
            drawImage(
                image = image,
                srcSize = srcSize,
                dstOffset = dstOffset,
                dstSize = dstSize,
                filterQuality = FilterQuality.High
            )
        }

        // Reflejo hacia abajo, para rellenar el resto de la pantalla.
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
        fontSize = 30.sp,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        softWrap = false,
        overflow = if (ellipsize) TextOverflow.Ellipsis else TextOverflow.Clip,
        modifier = modifier
    )
}

/**
 * Título en una sola línea. Si no cabe, se muestra cortado con "..." y,
 * tras una breve pausa, se desplaza solo hasta que termina el título y
 * vuelve a su posición original. Se repite mientras sea la misma canción.
 */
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

            // Se recorre el título completo más un espacio: al terminar, la
            // segunda copia queda justo donde empezó la primera.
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

        // Medición invisible del ancho real del título.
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

            // Quieto: si no cabe, termina en "...".
            TitleText(text = text, ellipsize = true)
        }
    }
}