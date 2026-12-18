package com.nocturne.player.ui.components

import android.media.AudioManager
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.Background
import com.nocturne.player.ui.theme.Motion
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.skinIcon
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val DOT_SIZE_DP = 14f
private const val PILL_WIDTH_DP = 210f
private const val PILL_HEIGHT_DP = 40f
private const val PANEL_WIDTH_DP = 284f
private const val PANEL_HEIGHT_DP = 78f
private const val STAGE_ONE_END = 0.34f

@Composable
fun VolumeBarOverlay(
    visible: Boolean,
    artworkUri: Uri?,
    anchor: Rect?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pxPerDp = density.density
    val audioManager = remember(context) {
        context.getSystemService(AudioManager::class.java)
    }
    val maxVolume = remember(audioManager) {
        (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15)
            .coerceAtLeast(1)
    }

    var volume by remember {
        mutableIntStateOf(
            audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
        )
    }
    var interactionTick by remember { mutableIntStateOf(0) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var barWidthPx by remember { mutableIntStateOf(0) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val reveal = remember { Animatable(0f) }

    val artworkColor = rememberArtworkColor(artworkUri, fallback = Accent)
    val fillLight = remember(artworkColor) { lerp(artworkColor, Color.White, 0.62f) }
    val panelTop = remember(artworkColor) { lerp(Background, artworkColor, 0.20f) }
    val panelBottom = remember(artworkColor) { lerp(Background, artworkColor, 0.07f) }

    LaunchedEffect(visible) {
        if (visible) {
            volume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: volume
            dragFraction = null
            interactionTick++
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = Motion.Emphasized)
            )
        } else {
            dragFraction = null
            reveal.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 240, easing = Motion.Emphasized)
            )
        }
    }

    LaunchedEffect(visible, interactionTick) {
        if (visible) {
            delay(2800L)
            onDismiss()
        }
    }

    fun applyFraction(fraction: Float) {
        dragFraction = fraction.coerceIn(0f, 1f)
        val level = (fraction.coerceIn(0f, 1f) * maxVolume).roundToInt()
            .coerceIn(0, maxVolume)
        if (level == volume) return

        volume = level
        interactionTick++
        audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, level, 0)
    }

    val p = reveal.value
    if (p <= 0.001f && !visible) return

    val s1 = (p / STAGE_ONE_END).coerceIn(0f, 1f)
    val s2 = ((p - STAGE_ONE_END) / (1f - STAGE_ONE_END)).coerceIn(0f, 1f)
    val e1 = s1 * s1 * (3f - 2f * s1)
    val e2 = s2 * s2 * (3f - 2f * s2)

    val widthDp = DOT_SIZE_DP + (PILL_WIDTH_DP - DOT_SIZE_DP) * e1 +
        (PANEL_WIDTH_DP - PILL_WIDTH_DP) * e2
    val heightDp = DOT_SIZE_DP + (PILL_HEIGHT_DP - DOT_SIZE_DP) * e1 +
        (PANEL_HEIGHT_DP - PILL_HEIGHT_DP) * e2
    val radiusDp = 7f + (20f - 7f) * e1 + (26f - 20f) * e2
    val contentAlpha = ((p - 0.50f) / 0.35f).coerceIn(0f, 1f)

    val screenW = rootSize.width.toFloat().coerceAtLeast(1f)
    val screenH = rootSize.height.toFloat().coerceAtLeast(1f)
    val marginPx = 12f * pxPerDp
    val gapPx = 12f * pxPerDp

    val anchorCenterX = (anchor?.center?.x ?: (screenW / 2f))
        .coerceIn(marginPx, (screenW - marginPx).coerceAtLeast(marginPx))
    val anchorCenterY = anchor?.center?.y ?: (screenH - 140f * pxPerDp)

    val panelW = PANEL_WIDTH_DP * pxPerDp
    val panelH = PANEL_HEIGHT_DP * pxPerDp
    val pillW = PILL_WIDTH_DP * pxPerDp
    val pillH = PILL_HEIGHT_DP * pxPerDp
    val dotPx = DOT_SIZE_DP * pxPerDp

    val panelBottomPx = (anchor?.top ?: anchorCenterY) - gapPx
    val panelCenterX = (screenW / 2f)
    val panelCenterY = (panelBottomPx - panelH / 2f)
        .coerceAtLeast(panelH / 2f + marginPx)
    val pillCenterX = anchorCenterX.coerceIn(
        (marginPx + pillW / 2f).coerceAtMost(screenW / 2f),
        (screenW - marginPx - pillW / 2f).coerceAtLeast(screenW / 2f)
    )
    val pillCenterY = (panelBottomPx - pillH / 2f)
        .coerceAtLeast(pillH / 2f + marginPx)

    val wPx = widthDp * pxPerDp
    val hPx = heightDp * pxPerDp

    val centerX = anchorCenterX + (pillCenterX - anchorCenterX) * e1 +
        (panelCenterX - pillCenterX) * e2
    val centerY = anchorCenterY + (pillCenterY - anchorCenterY) * e1 +
        (panelCenterY - pillCenterY) * e2

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it }
            .pointerInput(visible) {
                detectTapGestures {
                    if (visible) onDismiss()
                }
            }
    ) {
        val shape = RoundedCornerShape(radiusDp.dp)
        val fraction = (dragFraction ?: (volume.toFloat() / maxVolume)).coerceIn(0f, 1f)

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (centerX - wPx / 2f).roundToInt(),
                        (centerY - hPx / 2f).roundToInt()
                    )
                }
                .size(widthDp.dp, heightDp.dp)
                .onSizeChanged { barWidthPx = it.width }
                .pointerInput(visible, maxVolume) {
                    if (!visible) return@pointerInput
                    detectTapGestures { offset ->
                        val width = barWidthPx.coerceAtLeast(1).toFloat()
                        applyFraction(offset.x / width)
                    }
                }
                .pointerInput(visible, maxVolume) {
                    if (!visible) return@pointerInput
                    detectDragGestures(
                        onDragStart = { offset ->
                            val width = barWidthPx.coerceAtLeast(1).toFloat()
                            applyFraction(offset.x / width)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val width = barWidthPx.coerceAtLeast(1).toFloat()
                            applyFraction(change.position.x / width)
                        },
                        onDragEnd = { dragFraction = null },
                        onDragCancel = { dragFraction = null }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(
                        elevation = if (p > 0.5f) 18.dp else 6.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = 0.50f),
                        spotColor = artworkColor.copy(alpha = 0.35f)
                    )
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                panelTop.copy(alpha = 0.94f),
                                panelBottom.copy(alpha = 0.97f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.42f),
                                artworkColor.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        ),
                        shape = shape
                    )
                    .drawWithContent {
                        drawContent()
                        if (widthDp > 60f) {
                            drawLine(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.34f),
                                        Color.Transparent
                                    ),
                                    startX = size.width * 0.14f,
                                    endX = size.width * 0.86f
                                ),
                                start = Offset(size.width * 0.14f, 1.dp.toPx()),
                                end = Offset(size.width * 0.86f, 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx()
                            )
                        }
                    }
            )

            if (contentAlpha > 0f) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp)
                        .graphicsLayer { alpha = contentAlpha },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val trackShape = RoundedCornerShape(24.dp)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 15.dp)
                            .clip(trackShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), trackShape)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .clip(trackShape)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(fillLight, artworkColor)
                                    )
                                )
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = skinIcon(
                                    if (volume == 0) Icons.Filled.VolumeOff
                                    else Icons.Filled.VolumeUp
                                ),
                                contentDescription = stringResource(R.string.player_volume),
                                tint = if (fraction > 0.16f) {
                                    lerp(Background, Color.Black, 0.35f)
                                } else {
                                    TextPrimary
                                },
                                modifier = Modifier.size(20.dp)
                            )

                            Spacer(modifier = Modifier.weight(1f))

                            Text(
                                text = "${(volume.toFloat() / maxVolume * 100f).roundToInt()}%",
                                color = if (fraction > 0.70f) {
                                    lerp(Background, Color.Black, 0.35f)
                                } else {
                                    TextPrimary
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
