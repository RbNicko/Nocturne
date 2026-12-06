package com.nocturne.player.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Sutiles refracciones móviles para dar a la portada una apariencia submarina. */
@Composable
internal fun UnderwaterArtworkMask(
    seed: Int,
    modifier: Modifier = Modifier
) {
    val motion = rememberInfiniteTransition(label = "underwaterArtwork")
    val phase by motion.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "underwaterPhase"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas

        val seedPhase = seed * 0.73f
        drawRect(Color(0xFF1687A8).copy(alpha = 0.12f))

        val stroke = 0.9.dp.toPx()
        val samples = 48

        // Ondas horizontales suaves.
        for (row in 0..4) {
            val baseY = height * (row + 0.5f) / 5f
            val path = Path()
            for (sample in 0..samples) {
                val x = width * sample / samples
                val nx = x / width
                val wave = sin(nx * 2.0 * PI * 1.7 + phase + seedPhase).toFloat()
                val detail = sin(nx * 2.0 * PI * 3.1 - phase * 0.65 + row).toFloat()
                val y = baseY + height * (wave * 0.035f + detail * 0.012f)
                if (sample == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            drawPath(
                path = path,
                color = Color(0xFFB8F5FF).copy(alpha = 0.13f),
                style = Stroke(width = stroke)
            )
        }

        // Cruces curvadas que imitan la refracción de la luz bajo el agua.
        for (column in 0..3) {
            val baseX = width * (column + 0.5f) / 4f
            val path = Path()
            for (sample in 0..samples) {
                val y = height * sample / samples
                val ny = y / height
                val wave = sin(ny * 2.0 * PI * 1.5 - phase * 0.8 + seedPhase).toFloat()
                val detail = sin(ny * 2.0 * PI * 2.6 + phase * 0.55 + column).toFloat()
                val x = baseX + width * (wave * 0.035f + detail * 0.012f)
                if (sample == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            drawPath(
                path = path,
                color = Color(0xFF83E6F5).copy(alpha = 0.09f),
                style = Stroke(width = stroke)
            )
        }
    }
}
