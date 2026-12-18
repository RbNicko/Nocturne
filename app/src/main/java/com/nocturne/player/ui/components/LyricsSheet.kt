package com.nocturne.player.ui.components

import androidx.compose.ui.res.stringResource
import com.nocturne.player.R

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
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.ui.draw.blur
import com.nocturne.player.lyrics.animation.LyricsAnimationMode
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationResolver
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.core.LinearEasing
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LyricsOverlay(
    state: LyricsUiState,
    positionMs: () -> Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    seekRevision: Int,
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
                        text = stringResource(R.string.lyrics_searching),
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
                        text = when {
                            state.onlineError ->
                                stringResource(R.string.lyrics_network_error)
                            state.onlineDisabled ->
                                stringResource(R.string.lyrics_not_stored)
                            else ->
                                stringResource(R.string.lyrics_not_found)
                        },
                        color = TextSecondary,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )

                    if (state.onlineError || !state.onlineDisabled) {
                        TextButton(onClick = onRetry) {
                            Text(text = stringResource(R.string.action_retry), color = Accent)
                        }
                    }
                }
            }
        }

        is LyricsUiState.Found -> {
            val lyrics = state.lyrics
            val lyricsEndMs = remember(lyrics) { resolveLyricsEndMs(lyrics) }
            val currentPositionForEnd by remember(lyrics) {
                derivedStateOf { positionMs() }
            }
            val lyricsFinished = lyricsEndMs != null &&
                currentPositionForEnd > lyricsEndMs
            val lyricsAlpha by animateFloatAsState(
                targetValue = if (lyricsFinished) 0f else 1f,
                animationSpec = tween(durationMillis = 1500),
                label = "lyricsEndFade"
            )

            Box(
                modifier = modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = lyricsAlpha }
                    .background(Color.Black.copy(alpha = 0.55f))
            ) {
                if (lyrics.isSynced) {
                SyncedLyricsOverlay(
                    activeLineOffsetFraction = activeLineOffsetFraction,
                    topExtensionPx = topExtensionPx,
                    lyrics = lyrics,
                    positionMs = positionMs,
                    isPlaying = isPlaying,
                    seekRevision = seekRevision,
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


private const val LAST_LINE_FALLBACK_MS = 5000L

private fun resolveLyricsEndMs(lyrics: Lyrics): Long? {
    if (!lyrics.isSynced) return null

    val ordered = lyrics.synced.sortedBy { it.timeMs }
    var lastEnd = 0L

    ordered.forEachIndexed { index, line ->
        val nextStart = ordered.getOrNull(index + 1)?.timeMs
        val segmentEnd = line.segments.mapNotNull { it.endMs }.maxOrNull()
        val fallbackStart = line.segments.maxOfOrNull { it.startMs } ?: line.timeMs
        val end = line.endTimeMs
            ?: segmentEnd
            ?: nextStart
            ?: (fallbackStart + LAST_LINE_FALLBACK_MS)

        if (end > lastEnd) lastEnd = end
    }

    return lastEnd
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
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    seekRevision: Int,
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

    var visualPositionMs by remember {
        mutableStateOf(positionMs())
    }

    LaunchedEffect(isPlaying, lines, seekRevision) {
        if (!isPlaying) {
            snapshotFlow { positionMs() }.collect { position ->
                visualPositionMs = position
            }
        } else {

            var observedPosition = positionMs()
            var anchorPosition = observedPosition
            var anchorFrameNanos: Long? = null

            while (true) {
                val frameNanos = withFrameNanos { it }
                val latestPosition = positionMs()

                val startFrame = anchorFrameNanos
                    ?: frameNanos.also {
                        anchorFrameNanos = it
                    }

                val elapsedMs = (frameNanos - startFrame) / 1_000_000L
                val predictedPosition = anchorPosition + elapsedMs

                if (latestPosition != observedPosition) {
                    observedPosition = latestPosition

                    val error = latestPosition - predictedPosition

                anchorPosition = maxOf(
                    visualPositionMs,
                    predictedPosition + error / 4L
                )

                    anchorFrameNanos = frameNanos
                }

                val correctedPosition = anchorPosition +
                    ((frameNanos - (anchorFrameNanos ?: frameNanos)) / 1_000_000L)

                visualPositionMs = maxOf(
                    visualPositionMs,
                    correctedPosition
                )
            }
        }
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
        verticalArrangement = Arrangement.spacedBy(30.dp)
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

            val fontSize = if (isBcv) 22.sp else 28.sp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .graphicsLayer {
                        alpha = bcvAlpha * distanceAlpha
                        translationY = translation
                        scaleX = 1f
                        scaleY = scale

                        transformOrigin = when {
                            isBcv -> TransformOrigin.Center
                            line.voiceId == "v2" -> TransformOrigin(1f, 0.5f)
                            else -> TransformOrigin(0f, 0.5f)
                        }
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
                    positionMs = visualPositionMs,
                    fontSize = fontSize,
                    textAlign = textAlign,
                    glowEnabled = animationProfile.wordGlowEnabled,
                    nextSegmentStartMs = nextSegmentStartByLine[index],
                    isForegroundActive = isForegroundActive,
                    onClick = { onSeek(line.timeMs) }
                )
                } else {
                    Text(
                        text = line.text.ifBlank { "♪" },
                        color = lineColor,
                        style = androidx.compose.ui.text.TextStyle(
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.4f,
                            fontWeight = if (hasSegments) {
                                FontWeight.ExtraBold
                            } else if (isActive) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Medium
                            }
                        ),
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
                text = stringResource(R.string.lyrics_source, lyrics.source),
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
    isForegroundActive: Boolean,
    onClick: () -> Unit
) {
    val segments = remember(line.segments) {
        line.segments.sortedBy { it.startMs }
    }

    val animatedPositionMs = positionMs.toFloat()

    val segmentRanges = remember(line.text, segments) {
        val ranges = mutableListOf<Triple<Int, Int, Int>>()
        var cursor = 0

        segments.forEachIndexed { index, segment ->
            val visibleText = segment.text.trim()

            if (visibleText.isNotEmpty()) {
                val start = line.text.indexOf(
                    visibleText,
                    startIndex = cursor
                )

                if (start >= 0) {
                    val end = start + visibleText.length
                    ranges.add(Triple(index, start, end))
                    cursor = end
                }
            }
        }
        ranges
    }

    val activeSegmentIndex = segments.indexOfLast {
        animatedPositionMs >= it.startMs.toFloat()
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
            animatedPositionMs >= segment.startMs.toFloat()
        ) {
            (
                (animatedPositionMs - segment.startMs.toFloat()) /
                    (endMs - segment.startMs).toFloat()
            ).coerceIn(0f, 1f)
        } else {
            if (animatedPositionMs >= segment.startMs.toFloat()) {
                1f
            } else {
                0f
            }
        }
    } ?: 0f

    val glowBlurPx = with(LocalDensity.current) {
        7.dp.toPx()
    }

    var textLayoutResult by remember {
        mutableStateOf<TextLayoutResult?>(null)
    }

    val lyricText = remember(
        line.text,
        segments,
        segmentRanges,
        animatedPositionMs,
        activeSegmentIndex,
        activeProgress,
        glowEnabled,
        glowBlurPx
    ) {
        buildAnnotatedString {
            append(line.text)

            segmentRanges.forEach { (index, start, end) ->
                val segment = segments[index]

                val revealed =
                    animatedPositionMs >= segment.startMs.toFloat()

                val isActive = index == activeSegmentIndex


                val segmentAlpha = when {
                    !revealed -> 0.42f
                    isActive -> 0.42f + 0.58f * activeProgress
                    else -> 1f
                }

                addStyle(
                    SpanStyle(
                        color = Color.White.copy(
                            alpha = segmentAlpha * if (isForegroundActive) {
                                1f
                            } else {
                                0.82f
                            }
                        ),
                        shadow = if (glowEnabled && isActive && activeProgress > 0f) {
                            Shadow(
                                color = Color.White.copy(
                                    alpha = 0.42f * activeProgress
                                ),
                                offset = Offset.Zero,
                                blurRadius = glowBlurPx
                            )
                        } else {
                            null
                        }
                    ),
                    start,
                    end
                )
            }
        }
    }

Box(
    modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onClick)
        .padding(vertical = 4.dp)
) {
    Text(
        text = line.text,
        color = Color.White.copy(alpha = 0.42f),
        style = androidx.compose.ui.text.TextStyle(
        fontSize = fontSize,
        lineHeight = fontSize * 1.4f,
        fontWeight = FontWeight.ExtraBold
        ),
        textAlign = textAlign,
        modifier = Modifier.fillMaxWidth(),
        onTextLayout = { layoutResult ->
            textLayoutResult = layoutResult
        }
    )

    Text(
        text = line.text,
        color = Color.White,
        style = androidx.compose.ui.text.TextStyle(
        fontSize = fontSize,
        lineHeight = fontSize * 1.4f,
        fontWeight = FontWeight.ExtraBold
        ),
        textAlign = textAlign,
        modifier = Modifier
            .fillMaxWidth()
        .drawWithContent {
            val layout = textLayoutResult

            if (layout != null && activeSegmentIndex >= 0) {
                val range = segmentRanges.getOrNull(activeSegmentIndex)

                if (range != null) {
                    val (_, start, end) = range
                    val activeLine = layout.getLineForOffset(start)

                    val revealPath = androidx.compose.ui.graphics.Path()

                    for (lineIndex in 0 until activeLine) {
                        val previousLineStart = layout.getLineStart(lineIndex)
                        val previousLineEnd = layout.getLineEnd(
                            lineIndex,
                            visibleEnd = true
                        )

                        var previousGlyphTop = Float.POSITIVE_INFINITY
                        var previousGlyphBottom = Float.NEGATIVE_INFINITY

                        for (offset in previousLineStart until previousLineEnd) {
                            val glyphBounds = layout.getBoundingBox(offset)

                            previousGlyphTop = minOf(
                                previousGlyphTop,
                                glyphBounds.top
                            )

                            previousGlyphBottom = maxOf(
                                previousGlyphBottom,
                                glyphBounds.bottom
                            )
                        }

                        if (
                            previousGlyphTop.isFinite() &&
                            previousGlyphBottom.isFinite()
                        ) {
                            revealPath.addRect(
                                Rect(
                                    left = layout.getLineLeft(lineIndex),
                                    top = previousGlyphTop,
                                    right = layout.getLineRight(lineIndex),
                                    bottom = previousGlyphBottom
                                )
                            )
                        }
                    }

                    val startX = layout.getBoundingBox(start).left
                    val endX = layout.getCursorRect(end).left

                    val revealX = startX + (endX - startX) * activeProgress

                    val lineLeft = layout.getLineLeft(activeLine)

                    val lineStart = layout.getLineStart(activeLine)
                    val lineEnd = layout.getLineEnd(activeLine, visibleEnd = true)

                    var glyphTop = Float.POSITIVE_INFINITY
                    var glyphBottom = Float.NEGATIVE_INFINITY

                    for (offset in lineStart until lineEnd) {
                        val glyphBounds = layout.getBoundingBox(offset)

                        glyphTop = minOf(glyphTop, glyphBounds.top)
                        glyphBottom = maxOf(glyphBottom, glyphBounds.bottom)
                    }

                    if (revealX > lineLeft) {
                        revealPath.addRect(
                            Rect(
                                left = lineLeft,
                                top = glyphTop,
                                right = revealX,
                                bottom = glyphBottom
                            )
                        )
                    }

                    clipPath(revealPath) {
                        this@drawWithContent.drawContent()
                    }
                }
            }
        }
    )
}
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
            text = stringResource(R.string.lyrics_source, lyrics.source),
            color = TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 24.dp)
        )
    }
}