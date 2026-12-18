package com.nocturne.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.nocturne.player.ui.theme.Background
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

private const val INTRO_DURATION_NANOS = 2_450_000_000L

private const val P_TRAVEL_START = 0.06f
private const val P_TRAVEL_END = 0.26f
private const val P_TRACE_END = 0.56f
private const val P_HOLD_END = 0.68f

private fun smooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun phase(t: Float, start: Float, end: Float): Float =
    smooth((t - start) / (end - start))

/**
 * Linea con estela tipo estrella fugaz: el brillo se concentra en la cabeza
 * y se desvanece hacia la cola.
 */
private fun DrawScope.glowTrail(
    tail: Offset,
    head: Offset,
    alpha: Float
) {
    if (alpha <= 0.001f) return
    if ((head - tail).getDistance() <= 0.5f) return

    fun line(widthDp: Float, peak: Float) {
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = peak * 0.30f * alpha),
                    Color.White.copy(alpha = peak * alpha)
                ),
                start = tail,
                end = head
            ),
            start = tail,
            end = head,
            strokeWidth = widthDp.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    line(22f, 0.12f)
    line(7f, 0.30f)
    line(1.8f, 0.96f)
}

private fun DrawScope.glowPath(path: Path, alpha: Float) {
    if (alpha <= 0.001f) return
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.12f * alpha),
        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.30f * alpha),
        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.96f * alpha),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
fun LaunchIntroOverlay(
    onFinished: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var visible by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            progress = ((now - start).toFloat() / INTRO_DURATION_NANOS)
                .coerceIn(0f, 1f)
            if (progress >= 1f) break
        }
        visible = false
        onFinished()
    }

    if (!visible) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val cx = w / 2f
            val cy = h * 0.46f
            val r = min(w, h) * 0.16f

            val outer = Path().apply {
                addOval(Rect(cx - r, cy - r, cx + r, cy + r))
            }
            val inner = Path().apply {
                val ix = cx + r * 0.46f
                val iy = cy - r * 0.20f
                val ir = r * 0.82f
                addOval(Rect(ix - ir, iy - ir, ix + ir, iy + ir))
            }
            val moon = Path.combine(PathOperation.Difference, outer, inner)

            val measure = PathMeasure()
            measure.setPath(moon, false)
            val length = measure.length
            if (length <= 0f) {
                drawRect(Background)
                return@Canvas
            }

            val tipA = measure.getPosition(0f)
            val tipB = measure.getPosition(length * 0.5f)
            val cornerTL = Offset(0f, 0f)
            val cornerBR = Offset(w, h)

            // La salida es un fundido: el fondo y la luna se desvanecen
            // dejando ver la pantalla de la app debajo.
            val exitE = if (t >= P_HOLD_END) {
                smooth((t - P_HOLD_END) / (1f - P_HOLD_END))
            } else {
                0f
            }
            val overlayAlpha = 1f - exitE
            if (overlayAlpha > 0.001f) {
                drawRect(Background.copy(alpha = overlayAlpha))
            }

            when {
                t < P_TRAVEL_END -> {
                    val e = smooth(phase(t, P_TRAVEL_START, P_TRAVEL_END))
                    if (e > 0f) {
                        fun shootingStar(from: Offset, to: Offset) {
                            val head = lerp(from, to, e)
                            val trailAlpha =
                                if (e <= 0.72f) 1f
                                else 1f - smooth((e - 0.72f) / 0.28f)
                            val tailT = (e - 0.42f * trailAlpha).coerceAtLeast(0f)
                            val tail = lerp(from, to, tailT)
                            glowTrail(tail, head, trailAlpha)
                            drawGlowDot(head, trailAlpha)
                        }
                        shootingStar(cornerTL, tipA)
                        shootingStar(cornerBR, tipB)
                    }
                }

                t < P_TRACE_END -> {
                    val e = phase(t, P_TRAVEL_END, P_TRACE_END)
                    val half = length * 0.5f
                    val traceLen = half * e

                    val segA = Path()
                    measure.getSegment(0f, traceLen.coerceAtMost(half), segA, true)
                    glowPath(segA, 0.80f)

                    val segB = Path()
                    measure.getSegment(half, (half + traceLen).coerceAtMost(length), segB, true)
                    glowPath(segB, 0.80f)

                    // Estela brillante junto a la cabeza, que se disuelve.
                    val trailLen = half * 0.22f
                    val trailStart = (traceLen - trailLen).coerceAtLeast(0f)
                    val trailEnd = traceLen.coerceAtMost(half)
                    if (trailEnd - trailStart > 1f) {
                        val cometA = Path()
                        measure.getSegment(trailStart, trailEnd, cometA, true)
                        glowPath(cometA, 0.95f)

                        val cometB = Path()
                        measure.getSegment(half + trailStart, half + trailEnd, cometB, true)
                        glowPath(cometB, 0.95f)
                    }

                    val headA = measure.getPosition(traceLen.coerceAtMost(half))
                    val headB = measure.getPosition((half + traceLen).coerceAtMost(length))
                    drawGlowDot(headA, 0.95f)
                    drawGlowDot(headB, 0.95f)
                }

                t < P_HOLD_END -> {
                    val hold = (t - P_TRACE_END) / (P_HOLD_END - P_TRACE_END)
                    val pulse = 1f + 0.06f * sin(hold * PI).toFloat()
                    drawMoonFill(moon, cx, cy, r, pulse, 1f)
                    glowPath(moon, 0.95f)
                    drawGlowDot(tipA, 1f)
                    drawGlowDot(tipB, 1f)
                }

                else -> {
                    val k = (1f - exitE).coerceIn(0f, 1f)
                    drawMoonFill(moon, cx, cy, r, 1f + 0.05f * exitE, k)
                    glowPath(moon, 0.95f * k)
                    drawGlowDot(tipA, k)
                    drawGlowDot(tipB, k)
                }
            }
        }
    }
}

private fun DrawScope.drawMoonFill(
    moon: Path,
    cx: Float,
    cy: Float,
    radius: Float,
    scale: Float,
    alpha: Float
) {
    if (alpha <= 0.001f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.22f * alpha),
                Color.White.copy(alpha = 0.08f * alpha),
                Color.Transparent
            ),
            center = Offset(cx, cy),
            radius = radius * 2.1f * scale
        ),
        radius = radius * 2.1f * scale,
        center = Offset(cx, cy)
    )
    drawPath(
        path = moon,
        color = Color.White.copy(alpha = 0.92f * alpha)
    )
}

private fun DrawScope.drawGlowDot(center: Offset, alpha: Float) {
    if (alpha <= 0.001f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.45f * alpha),
                Color.Transparent
            ),
            center = center,
            radius = 12.dp.toPx()
        ),
        radius = 12.dp.toPx(),
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.95f * alpha),
        radius = 2.dp.toPx(),
        center = center
    )
}
