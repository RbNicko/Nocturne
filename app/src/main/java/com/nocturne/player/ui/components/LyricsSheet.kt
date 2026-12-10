
package com.nocturne.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.data.LyricLine
import com.nocturne.player.data.LyricSegment
import com.nocturne.player.data.LyricSegmentType
import com.nocturne.player.data.Lyrics
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextSecondary
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.draw.blur
import com.nocturne.player.lyrics.animation.LyricsAnimationMode
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationResolver
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer

@Composable
fun LyricsOverlay(
    state: LyricsUiState,
    positionMs: () -> Long,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    activeLineOffsetFraction: Float = 0.5f,
    topExtensionPx: Int = 0,
    lyricsAnimationSettings: LyricsAnimationSettings,
    animationMode: LyricsAnimationMode,
    modifier: Modifier = Modifier
) {
    when (state) {
        LyricsUiState.Idle,
        LyricsUiState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Accent)

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Buscando la letra...",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }

        is LyricsUiState.NotFound -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.onlineDisabled) {
                            "Esta canción no trae letra guardada. Activa " +
                                "«Letras en línea» en Ajustes para buscarla " +
                                "en internet."
                        } else {
                            "No encontramos la letra de esta canción."
                        },
                        color = TextSecondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )

                    if (!state.onlineDisabled) {
                        TextButton(onClick = onRetry) {
                            Text(text = "Reintentar", color = Accent)
                        }
                    }
                }
            }
        }

        is LyricsUiState.Found -> {
            val lyrics = state.lyrics

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                if (lyrics.isSynced) {
                SyncedLyricsOverlay(
                    activeLineOffsetFraction = activeLineOffsetFraction,
                    topExtensionPx = topExtensionPx,
                    lyrics = lyrics,
                    positionMs = positionMs,
                    onSeek = onSeek,
                    lyricsAnimationSettings = lyricsAnimationSettings,
                    animationMode = animationMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
                } else {
                    PlainLyricsOverlay(
                        lyrics = lyrics,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )
                }
            }
        }
    }
}


private fun lyricVoiceKey(voiceId: String?): String =
    when (voiceId?.lowercase()) {
        null, "lead", "v1" -> "v1"
        "background", "bg", "bv", "bcv" -> "bcv"
        else -> voiceId.orEmpty().lowercase()
    }

@Composable
private fun SyncedLyricsOverlay(
    lyrics: Lyrics,
    positionMs: () -> Long,
    onSeek: (Long) -> Unit,
    activeLineOffsetFraction: Float,
    topExtensionPx: Int,
    lyricsAnimationSettings: LyricsAnimationSettings,
    animationMode: LyricsAnimationMode,
    modifier: Modifier = Modifier
) {
    val lines = lyrics.synced
    val listState = rememberLazyListState()

    val animationProfile = remember(lyricsAnimationSettings, animationMode) {
    LyricsAnimationResolver.resolve(
        settings = lyricsAnimationSettings,
        mode = animationMode
        )
    }
    
    val currentPosition by remember(lines) {
        derivedStateOf { positionMs() }
    }

val lineEndTimes = remember(lines) {
    lines.indices.map { index ->
        val line = lines[index]

        fun voiceKey(voiceId: String?): String =
            when (voiceId?.trim()?.lowercase()) {
                null, "lead", "v1" -> "v1"
                "background", "bcv" -> "bcv"
                else -> voiceId.orEmpty().trim().lowercase()
            }

        val currentVoice = lyricVoiceKey(line.voiceId)

        val nextSameVoice = (index + 1 until lines.size)
            .firstOrNull { nextIndex ->
                val nextLine = lines[nextIndex]

                lyricVoiceKey(nextLine.voiceId) == currentVoice &&
                    nextLine.timeMs > line.timeMs
            }

        line.endTimeMs
            ?: nextSameVoice?.let { lines[it].timeMs }
            ?: Long.MAX_VALUE
    }
}

val activeIndices = lines.indices.filter { index ->
    val line = lines[index]
    val end = lineEndTimes[index]

    currentPosition >= line.timeMs &&
        currentPosition < end
}

val focusedLineIndex = lines.indices.lastOrNull { index ->
    lyricVoiceKey(lines[index].voiceId) != "bcv" &&
        lines[index].timeMs <= currentPosition
}

val firstLineIndex = lines.indices.firstOrNull { index ->
    lyricVoiceKey(lines[index].voiceId) != "bcv"
}

val focusIndex = focusedLineIndex ?: firstLineIndex

val activeBackgroundIndices = activeIndices.filter { index ->
    lyricVoiceKey(lines[index].voiceId) == "bcv"
}

val backgroundAnchorByIndex = remember(lines) {
    lines.indices.mapNotNull { backgroundIndex ->
        if (lyricVoiceKey(lines[backgroundIndex].voiceId) != "bcv") {
            return@mapNotNull null
        }

        val backgroundStart = lines[backgroundIndex].timeMs
        val anchorIndex = lines.indices.lastOrNull { leadIndex ->
            lyricVoiceKey(lines[leadIndex].voiceId) == "v1" &&
                lines[leadIndex].timeMs <= backgroundStart
        } ?: lines.indices.firstOrNull { leadIndex ->
            lyricVoiceKey(lines[leadIndex].voiceId) == "v1"
        }

        anchorIndex?.let { backgroundIndex to it }
    }.toMap()
}

val visibleBackgroundIndices = lines.indices.filter { index ->
    lyricVoiceKey(lines[index].voiceId) == "bcv" &&
        currentPosition >= lines[index].timeMs
}

val visibleOrder = remember(lines, visibleBackgroundIndices, backgroundAnchorByIndex) {
    buildList {
        lines.indices.forEach { index ->
            if (lyricVoiceKey(lines[index].voiceId) != "bcv") {
                add(index)
                visibleBackgroundIndices
                    .filter { backgroundAnchorByIndex[it] == index }
                    .forEach { add(it) }
            }
        }

        visibleBackgroundIndices
            .filter { backgroundAnchorByIndex[it] == null }
            .forEach { add(it) }
    }
}

val nextSegmentStartByLine = remember(lines) {
    val allSegmentStarts = lines.indices
        .filter { lyricVoiceKey(lines[it].voiceId) != "bcv" }
        .flatMap { index ->
            lines[index].segments.map { it.startMs }
        }
        .sorted()

    lines.indices.associateWith { index ->
        val lastSegmentStart = lines[index].segments
            .maxOfOrNull { it.startMs }
            ?: lines[index].timeMs

        allSegmentStarts.firstOrNull {
            it > lastSegmentStart
        }
    }
}

val waitingLineIndex = remember(
    lines,
    focusedLineIndex,
    currentPosition
) {
    val focused = focusedLineIndex

    if (focused == null) {
        null
    } else {
        val focusedLine = lines[focused]

        val nextWordStart = lines
            .filter {
                lyricVoiceKey(it.voiceId) != "bcv" &&
                    it.timeMs >= focusedLine.timeMs
            }
            .flatMap { it.segments }
            .map { it.startMs }
            .filter { it >= focusedLine.timeMs }
            .minOrNull()

        val previousLine = lines.indices.lastOrNull {
            it < focused &&
                lyricVoiceKey(lines[it].voiceId) != "bcv"
        }

        if (
            previousLine != null &&
            nextWordStart != null &&
            currentPosition < nextWordStart
        ) {
            previousLine
        } else {
            null
        }
    }
}

val activeIndex = focusIndex ?: activeBackgroundIndices.firstOrNull() ?: -1
val activeDisplayIndex = visibleOrder.indexOf(activeIndex)

var hasInitiallyPositioned by remember {
    mutableStateOf(false)
}

LaunchedEffect(activeDisplayIndex) {
    if (activeIndex >= 0) {
        val viewportHeight = snapshotFlow {
            listState.layoutInfo.viewportSize.height
        }.first { it > 0 }

        val effectiveExtension =
            topExtensionPx.coerceIn(0, viewportHeight - 1)

        val originalViewportHeight =
            (viewportHeight - effectiveExtension).coerceAtLeast(1)

        val scrollOffset = -(
            effectiveExtension +
                (originalViewportHeight * activeLineOffsetFraction).toInt()
        )

        if (!hasInitiallyPositioned) {
            listState.scrollToItem(
                index = activeDisplayIndex,
                scrollOffset = scrollOffset
            )

            hasInitiallyPositioned = true
        } else {
            listState.animateScrollToItem(
                index = activeDisplayIndex,
                scrollOffset = scrollOffset
            )
        }
    }
}
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 150.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        itemsIndexed(
            items = visibleOrder,
            key = { _, lineIndex -> lineIndex }
        ) { displayIndex, index ->
            val line = lines[index]

            val isActive = index in activeIndices
            val isFocusedLine = index == focusedLineIndex
            val isWaitingLine = index == waitingLineIndex
            val isForegroundVoice = lyricVoiceKey(line.voiceId) != "bcv"
            val isForegroundActive = isFocusedLine && isForegroundVoice

            val lineDistance = if (
                isFocusedLine ||
                (lyricVoiceKey(line.voiceId) == "bcv" && isActive) ||
                activeDisplayIndex < 0
            ) {
                0
            } else {
                kotlin.math.abs(displayIndex - activeDisplayIndex)
            }

val distanceAlpha by animateFloatAsState(
    targetValue = if (animationProfile.lineOpacityEnabled) {
        when (lineDistance) {
            0 -> 1f
            1 -> 0.72f
            2 -> 0.45f
            3 -> 0.28f
            else -> 0.16f
        }
    } else {
        1f
    },
    animationSpec = tween(
        if (animationProfile.durationMs == 0) 0 else 400
    ),
    label = "lyricDistanceAlpha_$index"
)

        val blurRadius by animateFloatAsState(
            targetValue = if (animationProfile.lineBlurEnabled) {
                when (lineDistance) {
                    0 -> 0f
                    1 -> 1.5f
                    2 -> 3f
                    3 -> 4.5f
                    else -> 6f
                }
            } else {
                0f
            },
            animationSpec = tween(
                if (animationProfile.durationMs == 0) 0 else 400
            ),
            label = "lyricBlur_$index"
        )

            val isBcv = lyricVoiceKey(line.voiceId) == "bcv"

            val textAlign = when {
                isBcv -> TextAlign.Center
                line.voiceId == "v2" -> TextAlign.End
                else -> TextAlign.Start
            }

            val alignment = when {
                isBcv -> Alignment.Center
                line.voiceId == "v2" -> Alignment.CenterEnd
                else -> Alignment.CenterStart
            }

            val bcvAlpha = if (isBcv) {
                if (currentPosition >= line.timeMs) 1f else 0f
            } else {
                1f
            }

            val translation by animateFloatAsState(
                targetValue = if (
                    animationProfile.lineTranslationEnabled && isForegroundActive
                ) {
                    -6f
                } else {
                    0f
                },
                animationSpec = tween(
                    if (animationProfile.durationMs == 0) 0 else 250
                ),
                label = "lyricTranslation_$index"
            )

            val scale by animateFloatAsState(
                targetValue = if (
                    animationProfile.lineScaleEnabled && isForegroundActive
                ) {
                    1.04f
                } else {
                    1f
                },
                animationSpec = tween(
                    if (animationProfile.durationMs == 0) 0 else 300
                ),
                label = "lyricScale_$index"
            )

            val lineColor by animateColorAsState(
                targetValue = if (isForegroundActive) {
                    Color.White
                } else {
                    Color.White.copy(alpha = 0.28f)
                },
                animationSpec = tween(250),
                label = "lyricLineColor_$index"
            )

            val fontSize = if (isBcv) 20.sp else 26.sp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .graphicsLayer {
                        alpha = bcvAlpha * distanceAlpha
                        translationY = translation
                        scaleX = scale
                        scaleY = scale
                    }
                    .blur(blurRadius.dp),
                contentAlignment = alignment
            ) {
                val hasSegments = line.segments.any {
                    it.type == LyricSegmentType.WORD ||
                        it.type == LyricSegmentType.SYLLABLE
                }

                if ((isActive || isFocusedLine || isWaitingLine) && hasSegments) {
                SegmentedLyricText(
                    line = line,
                    positionMs = currentPosition,
                    fontSize = fontSize,
                    textAlign = textAlign,
                    glowEnabled = animationProfile.wordGlowEnabled,
                    nextSegmentStartMs = nextSegmentStartByLine[index],
                    onClick = { onSeek(line.timeMs) }
                )
                } else {
                    Text(
                        text = line.text.ifBlank { "♪" },
                        color = lineColor,
                        fontSize = fontSize,
                        fontWeight = if (isActive) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        },
                        textAlign = textAlign,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSeek(line.timeMs) }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = "Letra: ${lyrics.source}",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}



@Composable
private fun SegmentedLyricText(
    line: LyricLine,
    positionMs: Long,
    fontSize: androidx.compose.ui.unit.TextUnit,
    textAlign: TextAlign,
    glowEnabled: Boolean,
    nextSegmentStartMs: Long?,
    onClick: () -> Unit
) {
    val segments = remember(line.segments) {
        line.segments.sortedBy { it.startMs }
    }

    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    var textLayoutResult by remember {
        mutableStateOf<TextLayoutResult?>(null)
    }

    val animatedPositionMs by animateFloatAsState(
        targetValue = positionMs.toFloat(),
        animationSpec = tween(durationMillis = 90),
        label = "lyric_animation_position"
    )

    // Localiza cada segmento dentro del texto original.
    val segmentRanges = remember(line.text, segments) {
        val ranges = mutableListOf<Triple<Int, Int, Int>>()
        var cursor = 0

        segments.forEachIndexed { index, segment ->
            val start = line.text.indexOf(
                segment.text,
                startIndex = cursor
            )

            if (start >= 0 && segment.text.isNotEmpty()) {
                val end = start + segment.text.length

                ranges.add(Triple(index, start, end))
                cursor = end
            }
        }

        ranges
    }

    val activeSegmentIndex = segments.indexOfLast {
        positionMs >= it.startMs
    }

    val activeRange = segmentRanges.firstOrNull {
        it.first == activeSegmentIndex
    }

    val activeSegment = segments.getOrNull(activeSegmentIndex)

    val nextStartMs = activeSegmentIndex
        .takeIf { it >= 0 }
        ?.let { segments.getOrNull(it + 1)?.startMs }
        ?: nextSegmentStartMs

    val activeProgress = activeSegment?.let { segment ->
        val endMs = segment.endMs
            ?: nextStartMs
            ?: line.endTimeMs

        if (
            endMs != null &&
            endMs > segment.startMs &&
            animatedPositionMs >= segment.startMs
        ) {
            (
                (animatedPositionMs - segment.startMs) /
                    (endMs - segment.startMs).toFloat()
            ).coerceIn(0f, 1f)
        } else {
            if (animatedPositionMs >= segment.startMs) 1f else 0f
        }
    } ?: 0f

    val effectIntensity = if (
        activeSegment != null &&
        (
            nextStartMs == null ||
                animatedPositionMs < nextStartMs.toFloat()
        )
    ) {
        activeProgress
    } else {
        0f
    }

    val annotatedText = remember(
        line.text,
        segments,
        segmentRanges,
        positionMs
    ) {
        buildAnnotatedString {
            append(line.text)

            segmentRanges.forEach { (index, start, end) ->
                val revealed = positionMs >= segments[index].startMs

                addStyle(
                    SpanStyle(
                        color = if (revealed) {
                            Color.White
                        } else {
                            Color.White.copy(alpha = 0.42f)
                        },
                        fontWeight = if (revealed) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        }
                    ),
                    start,
                    end
                )
            }
        }
    }

    val activeTextRange = activeRange?.let { (_, start, end) ->
        val originalText = line.text.substring(start, end)
        val leadingSpaces = originalText.indexOfFirst {
            !it.isWhitespace()
        }

        val trailingEnd = originalText.indexOfLast {
            !it.isWhitespace()
        }

        if (leadingSpaces >= 0 && trailingEnd >= leadingSpaces) {
            start + leadingSpaces to start + trailingEnd + 1
        } else {
            null
        }
    }

    val activeLayout = remember(
        activeTextRange,
        line.text,
        fontSize,
        activeSegmentIndex
    ) {
        activeTextRange?.let { (start, end) ->
            textMeasurer.measure(
                text = androidx.compose.ui.text.AnnotatedString(
                    line.text.substring(start, end)
                ),
                style = TextStyle(
                    color = Color.White,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold
                ),
                softWrap = false
            )
        }
    }

    val liftPx = with(density) { 5.dp.toPx() }
    val glowRadiusPx = with(density) { 18.dp.toPx() }

    Text(
        text = annotatedText,
        color = Color.White.copy(alpha = 0.42f),
        fontSize = fontSize,
        fontWeight = FontWeight.Medium,
        textAlign = textAlign,
        onTextLayout = {
            textLayoutResult = it
        },
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                val layout = textLayoutResult
                val range = activeTextRange

                if (
                    layout == null ||
                    range == null ||
                    activeLayout == null ||
                    activeProgress <= 0f
                ) {
                    drawContent()
                } else {
                    val (start, end) = range

                    val activePath = layout.getPathForRange(
                        start,
                        end
                    )

                val contentDrawScope = this

                clipPath(
                    path = activePath,
                    clipOp = ClipOp.Difference
                ) {
                    contentDrawScope.drawContent()
                }

                    // Recupera la posición original de la palabra.
                    val bounds = layout.getBoundingBox(start)

                    val activeBounds = activeLayout.getBoundingBox(0)

                    val originalLeft =
                        bounds.left - activeBounds.left

                    val originalTop =
                        bounds.top - activeBounds.top

                    val lift = liftPx * effectIntensity

                    // Dibuja la palabra sin alterar el espacio de la línea.
                    drawText(
                        textLayoutResult = activeLayout,
                        topLeft = Offset(
                            x = originalLeft,
                            y = originalTop - lift
                        ),
                        shadow = if (
                            glowEnabled &&
                            effectIntensity > 0.01f
                        ) {
                            Shadow(
                                color = Color.White.copy(
                                    alpha = 0.9f * effectIntensity
                                ),
                                offset = Offset.Zero,
                                blurRadius = glowRadiusPx * effectIntensity
                            )
                        } else {
                            null
                        }
                    )
                }
            }
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    )
}

@Composable
private fun PlainLyricsOverlay(
    lyrics: Lyrics,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        Text(
            text = lyrics.plain.orEmpty(),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 19.sp,
            lineHeight = 30.sp
        )

        Text(
            text = "Letra: ${lyrics.source}",
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}