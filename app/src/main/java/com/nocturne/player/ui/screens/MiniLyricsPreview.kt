package com.nocturne.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.nocturne.player.data.LyricLine
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import com.nocturne.player.lyrics.animation.LyricsAnimationMode
import com.nocturne.player.lyrics.animation.LyricsAnimationResolver
import com.nocturne.player.lyrics.animation.LyricsAnimationStyle

private const val ENTRY_LEAD_MS = 120L
private const val BASE_FONT_SIZE = 16f
private const val MIN_FONT_SIZE = 9f


@Composable
internal fun MiniLyricsPreview(
    lyricsState: LyricsUiState,
    positionMs: () -> Long,
    visible: Boolean,
    lyricsAnimationSettings: LyricsAnimationSettings,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false
) {
    val lines = remember(lyricsState) {
        (lyricsState as? LyricsUiState.Found)
            ?.lyrics
            ?.synced
            ?.asSequence()
            ?.filterNot { it.voiceId.isBackgroundPreviewVoice() }
            ?.sortedBy { it.timeMs }
            ?.toList()
            .orEmpty()
    }

    val currentLine by remember(lines, visible) {
        derivedStateOf {
            if (!visible) {
                null
            } else {
                val currentPositionMs = positionMs()
                lines.lastOrNull { line ->
                    line.text.isNotBlank() &&
                        line.timeMs <= currentPositionMs + ENTRY_LEAD_MS
                }
            }
        }
    }

        val animationProfile = remember(lyricsAnimationSettings) {
            LyricsAnimationResolver.resolve(
                settings = lyricsAnimationSettings,
                mode = LyricsAnimationMode.MINI
            )
        }


    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp),
        contentAlignment = if (singleLine) {
            Alignment.Center
        } else {
            Alignment.CenterStart
        }
    ) {
        val fontScale = LocalDensity.current.fontScale
        val availableWidthDp = maxWidth.value

        AnimatedContent(
            targetState = currentLine,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                val duration = animationProfile.durationMs

                when (animationProfile.transition) {
                    LyricsAnimationStyle.NONE -> {
                        EnterTransition.None togetherWith ExitTransition.None
                    }

                    LyricsAnimationStyle.FADE -> {
                        fadeIn(animationSpec = tween(duration)) togetherWith
                            fadeOut(animationSpec = tween(duration))
                    }

                    LyricsAnimationStyle.SLIDE -> {
                        slideInVertically(
                            animationSpec = tween(duration),
                            initialOffsetY = { height -> height }
                        ) togetherWith
                            slideOutVertically(
                                animationSpec = tween(duration),
                                targetOffsetY = { height -> -height }
                            )
                    }

                    LyricsAnimationStyle.FADE_SLIDE -> {
                        (slideInVertically(
                            animationSpec = tween(duration),
                            initialOffsetY = { height -> height }
                        ) + fadeIn(animationSpec = tween(duration))) togetherWith
                            (slideOutVertically(
                                animationSpec = tween(duration),
                                targetOffsetY = { height -> -height }
                            ) + fadeOut(animationSpec = tween(duration)))
                    }

                    else -> {
                        fadeIn(animationSpec = tween(duration)) togetherWith
                            fadeOut(animationSpec = tween(duration))
                    }
                }
            },
            label = "miniLyricLine"
        ) { line ->
            val layout = remember(
                line?.text,
                availableWidthDp,
                fontScale,
                singleLine
            ) {
                line?.text?.let {
                    if (singleLine) {
                        makeSingleLineLyricLayout(
                            text = it,
                            availableWidthDp = availableWidthDp,
                            fontScale = fontScale
                        )
                    } else {
                        makeLyricPreviewLayout(
                            text = it,
                            availableWidthDp = availableWidthDp,
                            fontScale = fontScale
                        )
                    }
                }
            }

            Text(
                text = layout?.text.orEmpty(),
                color = Color.White.copy(alpha = 0.88f),
                fontSize = (layout?.fontSize ?: BASE_FONT_SIZE).sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                style = if (
                animationProfile.transition == LyricsAnimationStyle.GLOW
                ) {
                    TextStyle(
                        shadow = Shadow(
                            color = Color.White.copy(alpha = 0.65f),
                            blurRadius = 12f
                        )
                    )
                } else {
                    TextStyle.Default
                },
                textAlign = if (singleLine) {
                    TextAlign.Center
                } else {
                    TextAlign.Start
                },
                maxLines = if (singleLine) 1 else 2,
                softWrap = false,
                overflow = TextOverflow.Clip,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun String?.isBackgroundPreviewVoice(): Boolean {
    val id = this?.trim()?.lowercase() ?: return false
    return id == "bg" ||
        id == "bv" ||
        id == "bcv" ||
        id == "background" ||
        id.startsWith("bg_") ||
        id.startsWith("bv") ||
        id.startsWith("bcv") ||
        id.startsWith("background_")
}

private data class LyricPreviewLayout(
    val text: String,
    val fontSize: Float
)

private fun makeLyricPreviewLayout(
    text: String,
    availableWidthDp: Float,
    fontScale: Float
): LyricPreviewLayout {
    val normalized = text.trim().replace(Regex("\\s+"), " ")
    val baseCapacity = (
        availableWidthDp / (BASE_FONT_SIZE * fontScale * 0.52f)
        ).toInt().coerceAtLeast(1)

    if (normalized.length <= baseCapacity) {
        return LyricPreviewLayout(normalized, BASE_FONT_SIZE)
    }

    val targetSplit = normalized.length / 2
    val splitIndex = normalized.indices
        .filter { normalized[it].isWhitespace() }
        .minByOrNull { kotlin.math.abs(it - targetSplit) }
        ?: targetSplit

    val firstLine = normalized.substring(0, splitIndex).trim()
    val secondLine = normalized.substring(splitIndex).trim()
    val widestLineLength = maxOf(firstLine.length, secondLine.length).coerceAtLeast(1)
    val fittingFontSize = (
        availableWidthDp / (widestLineLength * 0.52f * fontScale)
        ).coerceIn(MIN_FONT_SIZE, BASE_FONT_SIZE)

    return LyricPreviewLayout(
        text = "$firstLine\n$secondLine",
        fontSize = fittingFontSize
    )
}

private fun makeSingleLineLyricLayout(
    text: String,
    availableWidthDp: Float,
    fontScale: Float
): LyricPreviewLayout {
    val normalized = text.trim().replace(Regex("\\s+"), " ")

    val fittingFontSize = (
        availableWidthDp /
            (normalized.length.coerceAtLeast(1) * 0.56f * fontScale)
        ).coerceIn(6.5f, BASE_FONT_SIZE)

    return LyricPreviewLayout(
        text = normalized,
        fontSize = fittingFontSize
    )
}