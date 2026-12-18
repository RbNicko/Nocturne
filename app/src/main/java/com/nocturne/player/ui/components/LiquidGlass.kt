package com.nocturne.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

fun Modifier.liquidGlassSurface(
    shape: Shape,
    alphaBoost: Float = 1f
): Modifier =
    this
        .shadow(
            elevation = 14.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.42f),
            spotColor = Color.Black.copy(alpha = 0.48f)
        )
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (0.19f * alphaBoost).coerceAtMost(1f)),
                    Color.White.copy(alpha = (0.09f * alphaBoost).coerceAtMost(1f)),
                    Color(0xFF17202D).copy(alpha = (0.70f * alphaBoost).coerceAtMost(1f)),
                    Color(0xFF10131B).copy(alpha = (0.78f * alphaBoost).coerceAtMost(1f))
                )
            ),
            shape = shape
        )
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.48f),
                    Color.White.copy(alpha = 0.14f),
                    Color(0xFFB9D5FF).copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.10f)
                )
            ),
            shape = shape
        )
        .drawWithContent {
            drawContent()

            val highlightY = 1.dp.toPx()
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    startX = size.width * 0.12f,
                    endX = size.width * 0.88f
                ),
                start = Offset(size.width * 0.12f, highlightY),
                end = Offset(size.width * 0.88f, highlightY),
                strokeWidth = 1.dp.toPx()
            )
        }
