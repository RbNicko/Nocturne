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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import kotlin.random.Random
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.isActive
import androidx.compose.ui.graphics.Brush
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

enum class MiniPlayerEffectType {
    NONE,
    WAVE,
    GLOW_WAVE,
    PARTICLE_WAVE,
    RAIN
}

private data class LavaBubble(
    var x: Float,
    var y: Float,
    var velocityX: Float,
    var velocityY: Float,
    val radius: Float,
    val shape: Float,
    val phase: Float
)

@Composable
fun MiniPlayerEffect(
    effect: MiniPlayerEffectType,
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableFloatStateOf(0f) }
    var animationTick by remember { mutableFloatStateOf(0f) }
    var rainFlash by remember { mutableFloatStateOf(0f) }
    var rainFlashX by remember { mutableFloatStateOf(0.5f) }
    var sensorTiltX by remember { mutableFloatStateOf(0f) }
    var sensorTiltY by remember { mutableFloatStateOf(0f) }

    var rotationX by remember { mutableFloatStateOf(0f) }
    var rotationY by remember { mutableFloatStateOf(0f) }
    var smoothedTiltX by remember { mutableFloatStateOf(0f) }
    var smoothedTiltY by remember { mutableFloatStateOf(0f) }

    val context = LocalContext.current

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }


    val lavaBubbles = remember {
        List(14) {
            val sizeVariant = Random.nextFloat()

            LavaBubble(
                x = Random.nextFloat() * 0.76f + 0.12f,
                y = Random.nextFloat() * 0.55f + 0.20f,
                velocityX = (Random.nextFloat() - 0.5f) * 0.16f,
                velocityY = (Random.nextFloat() - 0.5f) * 0.16f,
                radius = when {
                    sizeVariant < 0.20f -> Random.nextFloat() * 0.045f + 0.095f
                    sizeVariant < 0.55f -> Random.nextFloat() * 0.035f + 0.060f
                    else -> Random.nextFloat() * 0.025f + 0.035f
                },
                shape = Random.nextFloat(),
                phase = Random.nextFloat() * 2f * PI.toFloat()
            )
        }
    }

        DisposableEffect(effect, isPlaying, sensorManager) {
        if (effect != MiniPlayerEffectType.GLOW_WAVE || !isPlaying) {
            onDispose { }
        } else {
            val accelerometer = sensorManager.getDefaultSensor(
                Sensor.TYPE_ACCELEROMETER
            )

            val gyroscope = sensorManager.getDefaultSensor(
                Sensor.TYPE_GYROSCOPE
            )

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    when (event.sensor.type) {
                        Sensor.TYPE_ACCELEROMETER -> {
                            sensorTiltX = (
                                event.values[0] / SensorManager.GRAVITY_EARTH
                            ).coerceIn(-1f, 1f)

                            sensorTiltY = (
                                event.values[1] / SensorManager.GRAVITY_EARTH
                            ).coerceIn(-1f, 1f)
                        }

                        Sensor.TYPE_GYROSCOPE -> {
                            rotationX = event.values[0].coerceIn(-8f, 8f)
                            rotationY = event.values[1].coerceIn(-8f, 8f)
                        }
                    }
                }

                override fun onAccuracyChanged(
                    sensor: Sensor?,
                    accuracy: Int
                ) = Unit
            }

            accelerometer?.let {
                sensorManager.registerListener(
                    listener,
                    it,
                    SensorManager.SENSOR_DELAY_GAME
                )
            }

            gyroscope?.let {
                sensorManager.registerListener(
                    listener,
                    it,
                    SensorManager.SENSOR_DELAY_GAME
                )
            }

            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect

        var lastFrame = withFrameNanos { it }

        while (true) {
            val frame = withFrameNanos { it }
            val delta = (frame - lastFrame) / 1_000_000_000f

            phase += delta * 0.85f

            lastFrame = frame
        }
    }

    LaunchedEffect(effect, isPlaying) {
    if (effect != MiniPlayerEffectType.GLOW_WAVE || !isPlaying) {
        return@LaunchedEffect
    }

    var lastFrame = withFrameNanos { it }

    while (isActive) {
        val frame = withFrameNanos { it }
        val delta = ((frame - lastFrame) / 1_000_000_000f)
            .coerceAtMost(0.032f)

    lastFrame = frame

    val smoothing = (delta * 4f).coerceIn(0f, 1f)

    smoothedTiltX += (sensorTiltX - smoothedTiltX) * smoothing
    smoothedTiltY += (sensorTiltY - smoothedTiltY) * smoothing

    lavaBubbles.forEach { bubble ->

        bubble.velocityX = (
            bubble.velocityX - smoothedTiltX * delta * 0.22f
        ).coerceIn(-0.32f, 0.32f)

        bubble.velocityY = (
            bubble.velocityY + smoothedTiltY * delta * 0.22f
        ).coerceIn(-0.32f, 0.32f)

        val driftX = sin(animationTick * 0.7f + bubble.phase) * 0.035f
        val driftY = sin(animationTick * 0.9f + bubble.phase * 1.3f) * 0.035f

        bubble.velocityX += driftX * delta
        bubble.velocityY += driftY * delta

        val damping = (1f - delta * 0.12f).coerceAtLeast(0f)
        bubble.velocityX *= damping
        bubble.velocityY *= damping

        bubble.x += bubble.velocityX * delta
        bubble.y += bubble.velocityY * delta

        val minX = bubble.radius
        val maxX = 1f - bubble.radius
        val minY = bubble.radius
        val maxY = 1f - bubble.radius

        if (bubble.x < minX) {
            bubble.x = minX
            bubble.velocityX = kotlin.math.abs(bubble.velocityX)
        } else if (bubble.x > maxX) {
            bubble.x = maxX
            bubble.velocityX = -kotlin.math.abs(bubble.velocityX)
        }

        if (bubble.y < minY) {
            bubble.y = minY
            bubble.velocityY = kotlin.math.abs(bubble.velocityY)
        } else if (bubble.y > maxY) {
            bubble.y = maxY
            bubble.velocityY = -kotlin.math.abs(bubble.velocityY)
        }
    }

        for (i in 0 until lavaBubbles.size) {
            for (j in i + 1 until lavaBubbles.size) {
                val a = lavaBubbles[i]
                val b = lavaBubbles[j]

                val dx = (b.x - a.x) * 1.5f
                val dy = b.y - a.y

                val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                val minDistance = (a.radius + b.radius) * 1.5f

                if (distance < minDistance && distance > 0.0001f) {
                    val nx = dx / distance
                    val ny = dy / distance

                    val overlap = minDistance - distance
                    val correction = overlap * 0.5f

                    a.x -= nx * correction / 1.5f
                    a.y -= ny * correction
                    b.x += nx * correction / 1.5f
                    b.y += ny * correction

                    val relativeVelocity =
                        (b.velocityX - a.velocityX) * nx / 1.5f +
                        (b.velocityY - a.velocityY) * ny
                    if (relativeVelocity < 0f) {
                        val impulse = relativeVelocity * 0.65f

                        a.velocityX += impulse * nx / 1.5f
                        a.velocityY += impulse * ny
                        b.velocityX -= impulse * nx / 1.5f
                        b.velocityY -= impulse * ny
                    }
                }
            }
        }
        lavaBubbles.forEach { bubble ->
            bubble.x = bubble.x.coerceIn(bubble.radius, 1f - bubble.radius)
            bubble.y = bubble.y.coerceIn(bubble.radius, 1f - bubble.radius)
        }

        animationTick += delta
    }
}

LaunchedEffect(effect, isPlaying) {
    if (effect != MiniPlayerEffectType.RAIN || !isPlaying) {
        rainFlash = 0f
        return@LaunchedEffect
    }

    while (true) {
        kotlinx.coroutines.delay(Random.nextLong(3500L, 7500L))

        rainFlashX = Random.nextFloat() * 0.8f + 0.1f

        rainFlash = 1f
        kotlinx.coroutines.delay(90L)

        rainFlash = 0.45f
        kotlinx.coroutines.delay(70L)

        rainFlash = 0f
    }
}

    Canvas(
        modifier = modifier.fillMaxSize()
    ) {
        val width = size.width
        val height = size.height
        val currentTick = animationTick


fun createBubblePath(
    center: Offset,
    radius: Float,
    shape: Float,
    time: Float
): Path {
    val path = Path()
    val points = 8
    val angleStep = (2f * PI.toFloat()) / points

    fun pointAt(index: Int): Offset {
        val angle = index * angleStep
    val deformation = 1f +
        sin(angle * 2f + shape * 6f + time * 0.65f) * 0.19f +
        sin(angle * 3f + shape * 4f - time * 0.4f) * 0.10f +
        sin(angle * 5f + shape * 8f + time * 0.3f) * 0.045f

        val r = radius * deformation

        return Offset(
            center.x + kotlin.math.cos(angle) * r,
            center.y + kotlin.math.sin(angle) * r
        )
    }

    val first = pointAt(0)
    path.moveTo(first.x, first.y)

    for (i in 0 until points) {
        val current = pointAt(i)
        val next = pointAt((i + 1) % points)

        val midpoint = Offset(
            (current.x + next.x) / 2f,
            (current.y + next.y) / 2f
        )

        path.quadraticTo(
            current.x,
            current.y,
            midpoint.x,
            midpoint.y
        )
    }

    path.close()
    return path
}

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
                    height * 0.13f,
                    1.5f,
                    0f,
                    height * 0.72f,
                    0.48f
                )

                filledWave(
                    height * 0.09f,
                    2f,
                    1.8f,
                    height * 0.72f,
                    0.32f
                )
            }


            MiniPlayerEffectType.GLOW_WAVE -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = 0.30f),
                            color.copy(alpha = 0.19f),
                            color.copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = Offset(width * 0.5f, height * 1.12f),
                        radius = width * 0.82f
                    ),
                    size = size
                )
                lavaBubbles.forEach { bubble ->
                    val radiusPx = bubble.radius * height

                    val center = Offset(
                        x = bubble.x * width,
                        y = bubble.y * height
                    )

                val proximity = lavaBubbles
                    .filter { it !== bubble }
                    .minOfOrNull { other ->
                        val dx = (other.x - bubble.x) * 1.5f
                        val dy = other.y - bubble.y
                        val distance = kotlin.math.sqrt(dx * dx + dy * dy)

                        val minDistance = (bubble.radius + other.radius) * 1.5f

                        (1f - (distance / (minDistance * 2.2f)))
                            .coerceIn(0f, 1f)
                    } ?: 0f

                    val bubblePath = createBubblePath(
                        center = center,
                        radius = radiusPx,
                        shape = bubble.shape,
                        time = currentTick + bubble.phase
                    )

                    drawPath(
                        path = bubblePath,
                        color = color.copy(
                            alpha = 0.08f + proximity * 0.12f
                        ),
                        style = Stroke(
                            width = radiusPx * (0.9f + proximity * 0.5f)
                        )
                    )

                    drawPath(
                        path = bubblePath,
                        color = color.copy(
                            alpha = 0.82f + proximity * 0.50f
                        )
                    )
                }
            }

            MiniPlayerEffectType.PARTICLE_WAVE -> {
                val particleCount = 38
                val gridSpacing = height / 5f

                for (row in 0..5) {
                    val rowOffset = row * gridSpacing

                    for (i in 0 until particleCount) {
                        val progress = i / (particleCount - 1f)
                        val x = progress * width

                        val wave = sin(
                            progress * 3f * 2f * PI.toFloat() +
                                phase
                        )

                        val y = rowOffset +
                            wave * gridSpacing * 0.14f

                        val radius = 1.2f + (i % 4) * 0.45f
                        val alpha = 0.30f + (i % 3) * 0.16f

                        drawCircle(
                            color = color.copy(alpha = alpha),
                            radius = radius,
                            center = Offset(x, y)
                        )
                    }
                }
            }

            MiniPlayerEffectType.RAIN -> {
                val particleCount = 28
                val cycle = phase * 10.0f / (2f * PI.toFloat())

                for (i in 0 until particleCount) {
                    val xPosition = ((i * 37) % 101) / 100f
                    val initialY = ((i * 53) % 97) / 97f

                    val speed = 0.8f + (i % 4) * 0.25f

                    val yPosition = (
                        initialY + cycle * speed
                    ) % 1f

                    val x = xPosition * width
                    val y = yPosition * height

                    val streakLength = 7f + (i % 5) * 3f

                    drawLine(
                        color = color.copy(
                            alpha = 0.22f + (i % 3) * 0.10f
                        ),
                        start = Offset(x, y),
                        end = Offset(x, y + streakLength),
                        strokeWidth = 1.9f
                    )
                }

                if (rainFlash > 0f) {
                    val flashCenter = Offset(
                        x = rainFlashX * width,
                        y = height * 0.5f
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = rainFlash * 0.32f),
                                color.copy(alpha = rainFlash * 0.24f),
                                color.copy(alpha = rainFlash * 0.10f),
                                Color.Transparent
                            ),
                            center = flashCenter,
                            radius = width * 0.48f
                        ),
                        radius = width * 0.48f,
                        center = flashCenter
                    )

                    drawCircle(
                        color = Color.White.copy(alpha = rainFlash * 0.16f),
                        radius = width * 0.12f,
                        center = flashCenter
                    )
                }
            }
        }
    }
}