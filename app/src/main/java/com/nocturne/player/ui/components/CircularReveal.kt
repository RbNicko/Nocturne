package com.nocturne.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.nocturne.player.ui.theme.Background
import com.nocturne.player.ui.theme.Motion
import kotlin.math.hypot
import kotlin.math.max

private class CircularRevealShape(
    private val origin: Offset,
    private val progress: () -> Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val p = progress().coerceIn(0f, 1f)
        val maxRadius = hypot(
            max(origin.x, size.width - origin.x).toDouble(),
            max(origin.y, size.height - origin.y).toDouble()
        ).toFloat()
        val radius = maxRadius * p
        val path = Path().apply {
            addOval(
                Rect(
                    origin.x - radius,
                    origin.y - radius,
                    origin.x + radius,
                    origin.y + radius
                )
            )
        }
        return Outline.Generic(path)
    }
}

@Composable
fun CircularRevealContent(
    origin: Offset?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(if (origin == null) 1f else 0f) }
    val revealShape = remember(origin) {
        CircularRevealShape(origin ?: Offset.Zero) { progress.value }
    }

    LaunchedEffect(Unit) {
        if (origin != null) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = Motion.SCREEN_ENTER_MS + 140,
                    easing = Motion.Emphasized
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                clip = true
                shape = revealShape
            }
            .background(Background)
    ) {
        content()
    }
}
