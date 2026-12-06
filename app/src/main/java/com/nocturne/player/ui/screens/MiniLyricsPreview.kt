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

private const val ENTRY_LEAD_MS = 120L
private const val LINE_TRANSITION_MS = 90
private const val BASE_FONT_SIZE = 16f
private const val MIN_FONT_SIZE = 9f

@Composable
internal fun MiniLyricsPreview(
    lyricsState: LyricsUiState,
    positionMs: Long,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val currentLine = remember(lyricsState, positionMs, visible) {
        val lines = (lyricsState as? LyricsUiState.Found)
            ?.lyrics
            ?.synced
            ?.asSequence()
            ?.filterNot { it.voiceId.isBackgroundPreviewVoice() }
            ?.sortedBy { it.timeMs }
            ?.toList()
            .orEmpty()

        if (!visible) {
            null
        } else {
            lines.lastOrNull { line ->
                line.text.isNotBlank() &&
                    line.timeMs <= positionMs + ENTRY_LEAD_MS
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val fontScale = LocalDensity.current.fontScale
        val availableWidthDp = maxWidth.value

        AnimatedContent(
            targetState = currentLine,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = {
                (slideInVertically(
                    animationSpec = tween(LINE_TRANSITION_MS),
                    initialOffsetY = { height -> height }
                ) + fadeIn(animationSpec = tween(LINE_TRANSITION_MS))) togetherWith
                    (slideOutVertically(
                        animationSpec = tween(LINE_TRANSITION_MS),
                        targetOffsetY = { height -> -height }
                    ) + fadeOut(animationSpec = tween(LINE_TRANSITION_MS)))
            },
            label = "miniLyricLine"
        ) { line ->
            val layout = remember(line?.text, availableWidthDp, fontScale) {
                line?.text?.let {
                    makeLyricPreviewLayout(
                        text = it,
                        availableWidthDp = availableWidthDp,
                        fontScale = fontScale
                    )
                }
            }

            Text(
                text = layout?.text.orEmpty(),
                color = Color.White.copy(alpha = 0.88f),
                fontSize = (layout?.fontSize ?: BASE_FONT_SIZE).sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Start,
                maxLines = 2,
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
