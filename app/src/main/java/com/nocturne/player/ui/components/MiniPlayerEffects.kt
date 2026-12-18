package com.nocturne.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

enum class MiniPlayerEffectType {
    NONE,
    WAVE,
    GLOW_WAVE,
    PARTICLE_WAVE,
    RAIN
}

fun miniPlayerEffectTypeOf(value: String): MiniPlayerEffectType = when (value) {
    "WAVE" -> MiniPlayerEffectType.WAVE
    "GLOW_WAVE" -> MiniPlayerEffectType.GLOW_WAVE
    "PARTICLE_WAVE" -> MiniPlayerEffectType.PARTICLE_WAVE
    "RAIN" -> MiniPlayerEffectType.RAIN
    else -> MiniPlayerEffectType.NONE
}

private fun shiftHue(color: Color, degrees: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    hsv[1] = max(hsv[1], 0.45f)
    hsv[2] = hsv[2].coerceIn(0.70f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun DrawScope.auroraWave(
    color: Color,
    phase: Float,
    palette: List<Color>,
    baseline: Float,
    amplitude: Float,
    frequency: Float,
    speed: Float,
    offset: Float,
    alpha: Float,
    filled: Boolean
) {
    val width = size.width
    val height = size.height
    val samples = 80
    val path = Path()

    for (s in 0..samples) {
        val t = s / samples.toFloat()
        val wave =
            sin(t * 2f * PI.toFloat() * frequency + phase * speed + offset) * 0.62f +
                sin(t * 2f * PI.toFloat() * frequency * 1.9f -
                    phase * speed * 0.55f + offset * 1.7f) * 0.38f
        val y = baseline * height - wave * amplitude * height

        if (s == 0) {
            path.moveTo(0f, y)
        } else {
            path.lineTo(t * width, y)
        }
    }

    val brush = Brush.horizontalGradient(
        colors = palette.map { it.copy(alpha = alpha) },
        startX = 0f,
        endX = width
    )

    if (filled) {
        path.lineTo(width, height)
        path.lineTo(0f, height)
        path.close()
        drawPath(path = path, brush = brush)
    } else {
        drawPath(
            path = path,
            brush = brush,
            style = Stroke(
                width = height * 0.014f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
fun MiniPlayerEffect(
    effect: MiniPlayerEffectType,
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect

        var lastFrame = withFrameNanos { it }

        while (true) {
            val frame = withFrameNanos { it }
            val delta = ((frame - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
            phase += delta * 0.85f
            lastFrame = frame
        }
    }

    val glowPalette = remember(color) {
        listOf(
            shiftHue(color, -120f),
            shiftHue(color, -60f),
            shiftHue(color, 0f),
            shiftHue(color, 60f),
            shiftHue(color, 120f),
            shiftHue(color, 180f)
        ).map { lerp(it, Color.White, 0.30f) }
    }

    Canvas(
        modifier = modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        fun wavePath(
            amplitude: Float,
            frequency: Float,
            offset: Float,
            baseline: Float
        ): Path {
            val path = Path()

            for (x in 0..120) {
                val progress = x / 120f
                val px = progress * width

                val angle = progress * frequency * 2f * PI.toFloat() +
                    phase + offset

                val secondaryWave = sin(
                    progress * 2.7f * 2f * PI.toFloat() +
                        phase * 0.65f + offset
                )

                val heightVariation = 0.72f + 0.28f * sin(
                    progress * 1.3f * 2f * PI.toFloat() + offset
                )

                val wave = (
                    sin(angle) * 0.75f +
                        secondaryWave * 0.25f
                    ) * heightVariation

                val py = baseline + wave * amplitude

                if (x == 0) {
                    path.moveTo(px, py)
                } else {
                    path.lineTo(px, py)
                }
            }

            return path
        }

        fun filledWave(
            amplitude: Float,
            frequency: Float,
            offset: Float,
            baseline: Float,
            alpha: Float
        ) {
            val path = wavePath(
                amplitude,
                frequency,
                offset,
                baseline
            )

            path.lineTo(width, height)
            path.lineTo(0f, height)
            path.close()

            drawPath(
                path = path,
                color = color.copy(alpha = alpha)
            )
        }

        when (effect) {

            MiniPlayerEffectType.NONE -> Unit

            MiniPlayerEffectType.WAVE -> {
                filledWave(
                    height * 0.12f,
                    1.2f,
                    1.6f,
                    height * 0.62f,
                    0.30f
                )

                filledWave(
                    height * 0.10f,
                    1.6f,
                    0f,
                    height * 0.72f,
                    0.48f
                )
            }

            MiniPlayerEffectType.GLOW_WAVE -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = 0.38f),
                            color.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.5f, height * 1.05f),
                        radius = width * 0.80f
                    ),
                    size = size
                )

                auroraWave(
                    color = color,
                    phase = phase,
                    palette = glowPalette,
                    baseline = 0.70f,
                    amplitude = 0.22f,
                    frequency = 0.95f,
                    speed = 0.75f,
                    offset = 0.4f,
                    alpha = 0.36f,
                    filled = true
                )

                auroraWave(
                    color = color,
                    phase = phase,
                    palette = glowPalette,
                    baseline = 0.79f,
                    amplitude = 0.18f,
                    frequency = 1.25f,
                    speed = -0.60f,
                    offset = 2.3f,
                    alpha = 0.46f,
                    filled = true
                )

                auroraWave(
                    color = color,
                    phase = phase,
                    palette = glowPalette,
                    baseline = 0.90f,
                    amplitude = 0.14f,
                    frequency = 1.55f,
                    speed = 0.90f,
                    offset = 4.2f,
                    alpha = 0.42f,
                    filled = true
                )

                auroraWave(
                    color = color,
                    phase = phase,
                    palette = glowPalette.map { lerp(it, Color.White, 0.35f) },
                    baseline = 0.78f,
                    amplitude = 0.18f,
                    frequency = 1.25f,
                    speed = -0.60f,
                    offset = 2.3f,
                    alpha = 0.50f,
                    filled = false
                )
            }

            MiniPlayerEffectType.PARTICLE_WAVE -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = 0.44f),
                            color.copy(alpha = 0.20f),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.5f, height * 1.02f),
                        radius = width * 0.78f
                    ),
                    size = size
                )

                val columns = 28
                val rows = 7
                val rowHeight = height / rows
                val dotBase = (height * 0.017f).coerceAtLeast(1.1f)
                val dotCore = lerp(color, Color.White, 0.55f)

                for (row in 0 until rows) {
                    for (i in 0 until columns) {
                        val progress = (i + 0.5f) / columns
                        val x = progress * width

                        val wave1 = sin(
                            progress * 2f * PI.toFloat() * 2.1f +
                                phase * 0.75f + row * 0.45f
                        )
                        val wave2 = sin(
                            progress * 2f * PI.toFloat() * 1.2f -
                                phase * 0.55f + row * 0.8f
                        )
                        val crest = (((wave1 * 0.65f + wave2 * 0.35f) + 1f) * 0.5f)
                            .coerceIn(0f, 1f)

                        val baseY = (row + 0.5f) * rowHeight
                        val y = baseY + (crest - 0.5f) * rowHeight * 0.35f

                        val radius = dotBase * (0.55f + crest * 1.05f)
                        val alpha = 0.14f + crest * 0.58f

                        if (crest > 0.58f) {
                            drawCircle(
                                color = color.copy(alpha = alpha * 0.28f),
                                radius = radius * 2.4f,
                                center = Offset(x, y)
                            )
                        }

                        drawCircle(
                            color = dotCore.copy(alpha = alpha),
                            radius = radius,
                            center = Offset(x, y)
                        )
                    }
                }

                auroraWave(
                    color = color,
                    phase = phase,
                    palette = glowPalette,
                    baseline = 0.94f,
                    amplitude = 0.10f,
                    frequency = 1.0f,
                    speed = 0.65f,
                    offset = 1.1f,
                    alpha = 0.46f,
                    filled = true
                )
            }

            MiniPlayerEffectType.RAIN -> {
                val dropCount = 46
                val strokeWidth = (height * 0.012f).coerceIn(1.0f, 2.2f)
                val slant = height * 0.035f

                for (i in 0 until dropCount) {
                    val xPosition = ((i * 37) % 101) / 100f
                    val initialY = ((i * 53) % 97) / 97f
                    val speed = 0.60f + (i % 7) * 0.13f
                    val yPosition = (initialY + phase * 0.95f * speed) % 1f

                    val x = xPosition * width
                    val headY = (-0.08f + yPosition * 1.16f) * height
                    val tailLength = height * (0.07f + (i % 5) * 0.032f)
                    val tailY = headY - tailLength
                    val tailX = x - slant * tailLength

                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                color.copy(alpha = 0.35f),
                                Color.White.copy(alpha = 0.72f)
                            ),
                            start = Offset(tailX, tailY),
                            end = Offset(x, headY)
                        ),
                        start = Offset(tailX, tailY),
                        end = Offset(x, headY),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )

                    drawCircle(
                        color = Color.White.copy(alpha = 0.82f),
                        radius = strokeWidth * 0.85f,
                        center = Offset(x, headY)
                    )
                }
            }
        }
    }
}
