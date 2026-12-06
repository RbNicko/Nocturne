package com.nocturne.player.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.nocturne.player.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@Composable
fun AlbumTitleMarquee(
    title: String,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(title, scrollState.maxValue) {
        val distance = scrollState.maxValue
        if (distance > 0) {
            val durationMs = (distance / 28f * 1_000f)
                .toInt()
                .coerceIn(1_800, 5_000)

            while (true) {
                delay(900)
                scrollState.animateScrollTo(
                    value = distance,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = LinearEasing
                    )
                )
                delay(600)
                scrollState.animateScrollTo(
                    value = 0,
                    animationSpec = tween(
                        durationMillis = (durationMs * 0.8f).toInt(),
                        easing = LinearEasing
                    )
                )
                delay(1_200)
            }
        }
    }

    Box(
        modifier = modifier
            .clipToBounds()
            .horizontalScroll(scrollState, enabled = false)
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
    }
}
