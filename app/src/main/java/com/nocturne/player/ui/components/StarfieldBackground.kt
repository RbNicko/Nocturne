package com.nocturne.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class BackgroundStar(
    val x: Float,
    val y: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val glow: Float,
    val twinkleAmount: Float,
    val phase: Float,
    val rate: Float,
    val drift: Float
)

private data class ShootingStar(
    val x: Float,
    val y: Float,
    val dx: Float,
    val dy: Float
)

@Composable
fun StarfieldBackground(modifier: Modifier = Modifier) {
    val enhancedStarIndices = remember {
        (0 until 76)
            .shuffled(Random(System.nanoTime()))
            .take(12)
            .toSet()
    }

    val stars = remember(enhancedStarIndices) {
        val random = Random(8127)
        List(76) { index ->
            val enhanced = index in enhancedStarIndices
            val baseRadius = random.nextFloat() * 0.75f + 0.35f
            val baseGlow = if (enhanced) {
                random.nextFloat() * 0.20f + 0.24f
            } else {
                random.nextFloat() * 0.05f
            }

            BackgroundStar(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radiusDp = baseRadius * if (enhanced) 1.15f else 1f,
                baseAlpha = random.nextFloat() * 0.34f + 0.24f,
                glow = if (enhanced) baseGlow * 1.5f else baseGlow,
                twinkleAmount = if (random.nextFloat() < 0.35f) {
                    random.nextFloat() * 0.22f + 0.08f
                } else {
                    random.nextFloat() * 0.04f
                },
                phase = random.nextFloat() * (2f * PI.toFloat()),
                rate = random.nextFloat() * 0.65f + 0.35f,
                drift = random.nextFloat() * 1.5f + 0.2f
            )
        }
    }

    val constellationLines = remember {
        listOf(
            listOf(Offset(0.08f, 0.20f), Offset(0.16f, 0.16f), Offset(0.22f, 0.23f), Offset(0.30f, 0.19f)),
            listOf(Offset(0.68f, 0.27f), Offset(0.75f, 0.22f), Offset(0.82f, 0.28f), Offset(0.91f, 0.20f)),
            listOf(Offset(0.16f, 0.62f), Offset(0.23f, 0.57f), Offset(0.29f, 0.64f), Offset(0.35f, 0.58f)),
            listOf(Offset(0.67f, 0.77f), Offset(0.75f, 0.72f), Offset(0.82f, 0.79f), Offset(0.90f, 0.73f))
        )
    }

    val skyMotion = rememberInfiniteTransition(label = "albumStarfield")
    val phase by skyMotion.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "starTwinklePhase"
    )
    val driftPhase by skyMotion.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "starDriftPhase"
    )

    val shotProgress = remember { Animatable(0f) }
    var shootingStar by remember { mutableStateOf<ShootingStar?>(null) }

    LaunchedEffect(Unit) {
        val random = Random(System.currentTimeMillis())
        while (true) {
            delay(random.nextLong(18_000L, 34_000L))
            shootingStar = ShootingStar(
                x = random.nextFloat() * 0.55f + 0.12f,
                y = random.nextFloat() * 0.42f + 0.04f,
                dx = random.nextFloat() * 0.20f + 0.22f,
                dy = random.nextFloat() * 0.16f + 0.12f
            )
            shotProgress.snapTo(0f)
            shotProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_300, easing = LinearEasing)
            )
            shootingStar = null
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(Color.Black)

        constellationLines.forEach { constellation ->
            constellation.zipWithNext().forEach { (from, to) ->
                drawLine(
                    color = Color(0xFF9DB9E8).copy(alpha = 0.11f),
                    start = Offset(from.x * size.width, from.y * size.height),
                    end = Offset(to.x * size.width, to.y * size.height),
                    strokeWidth = 0.7.dp.toPx()
                )
            }
        }

        stars.forEach { star ->
            val wanderX = cos((driftPhase + star.phase).toDouble()).toFloat() * star.drift
            val wanderY = sin((driftPhase * 0.7f + star.phase).toDouble()).toFloat() * star.drift
            val center = Offset(
                x = star.x * size.width + wanderX,
                y = star.y * size.height + wanderY
            )
            val twinkle = (sin((phase * star.rate + star.phase).toDouble()).toFloat() + 1f) / 2f
            val alpha = (star.baseAlpha + (twinkle - 0.5f) * star.twinkleAmount)
                .coerceIn(0.12f, 0.82f)
            val radius = star.radiusDp.dp.toPx()

            if (star.glow > 0.05f) {
                val glowRadius = radius * (5f + star.glow * 9f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFBFD8FF).copy(alpha = alpha * star.glow * 0.42f),
                            Color(0xFF8FB7FF).copy(alpha = alpha * star.glow * 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = center
                )
            }

            drawCircle(
                color = Color(0xFFEAF2FF).copy(alpha = alpha),
                radius = radius,
                center = center
            )
        }

        shootingStar?.let { shot ->
            val currentShotProgress = shotProgress.value
            val directionLength = sqrt((shot.dx * shot.dx + shot.dy * shot.dy).toDouble()).toFloat()
            val direction = Offset(shot.dx / directionLength, shot.dy / directionLength)
            val head = Offset(
                x = (shot.x + shot.dx * currentShotProgress) * size.width,
                y = (shot.y + shot.dy * currentShotProgress) * size.height
            )
            val tailLength = size.minDimension * 0.12f
            val tail = Offset(
                x = head.x - direction.x * tailLength,
                y = head.y - direction.y * tailLength
            )
            val visibility = (1f - kotlin.math.abs(currentShotProgress - 0.5f) * 2f)
                .coerceIn(0f, 1f)

            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFFB9D5FF).copy(alpha = 0.40f * visibility),
                        Color.White.copy(alpha = 0.86f * visibility)
                    ),
                    start = tail,
                    end = head
                ),
                start = tail,
                end = head,
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.62f * visibility),
                        Color.Transparent
                    ),
                    center = head,
                    radius = 10.dp.toPx()
                ),
                radius = 10.dp.toPx(),
                center = head
            )
        }
    }
}
