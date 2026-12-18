package com.nocturne.player.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.R
import com.nocturne.player.QueueItem
import com.nocturne.player.data.AudioQualityInfo
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.components.AudioQualityDetails
import com.nocturne.player.ui.components.GlassSheet
import com.nocturne.player.ui.components.QueueContent
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings

@Composable
internal fun BoxScope.OverlayLayer(
    compactLyricsTopPx: Int,
    compactLyricsHeight: Dp,
    showLyrics: Boolean,
    immersiveLyrics: Boolean,
    lyricsState: LyricsUiState,
    lyricsAnimationSettings: LyricsAnimationSettings,
    positionMs: () -> Long,
    seekRevision: Int,
    onSeek: (Long) -> Unit,
    onRetryLyrics: () -> Unit,
    onDismissLyrics: () -> Unit,
    showQuality: Boolean,
    volumeText: String,
    qualityInfo: AudioQualityInfo?,
    qualityLabel: String?,
    onDismissQuality: () -> Unit,
    showQueue: Boolean,
    playback: PlaybackUiState,
    queue: List<QueueItem>,
    onDismissQueue: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onPlayNextQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onTick: () -> Unit,
    onStrongTick: () -> Unit
) {
    val topExtension = 25.dp
    val topExtensionPx = with(LocalDensity.current) {
        topExtension.roundToPx()
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        0,
                        compactLyricsTopPx - topExtensionPx
                    )
                }
                .fillMaxWidth()
                .height(compactLyricsHeight + topExtension)
                .graphicsLayer {
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .clipToBounds()
                .drawWithContent {
                    drawContent()

                    val totalHeight = size.height.coerceAtLeast(1f)
                    val contentHeight =
                        (totalHeight - topExtensionPx).coerceAtLeast(1f)

                    val topFadeEnd =
                        ((topExtensionPx + contentHeight * 0.18f) /
                            totalHeight).coerceIn(0f, 1f)

                    val bottomFadeStart =
                        ((topExtensionPx + contentHeight * 0.78f) /
                            totalHeight).coerceIn(topFadeEnd, 1f)

                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.00f to Color.Transparent,
                                topFadeEnd to Color.Black,
                                bottomFadeStart to Color.Black,
                                1.00f to Color.Transparent
                            )
                        ),
                        blendMode = BlendMode.DstIn
                    )
                }
        ) {
            Box(
                modifier = Modifier
                .fillMaxWidth()
                .height(compactLyricsHeight + topExtension)
            ) {
                CompactLyricsLayer(
                    visible = showLyrics && !immersiveLyrics,
                    lyricsAnimationSettings = lyricsAnimationSettings,
                    state = lyricsState,
                    positionMs = positionMs,
                    seekRevision = seekRevision,
                    isPlaying = playback.isPlaying,
                    onSeek = onSeek,
                    onRetry = onRetryLyrics,
                    onDismiss = onDismissLyrics,
                    topExtensionPx = topExtensionPx,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    GlassSheet(
        visible = showQuality,
        onDismiss = onDismissQuality,
        title = stringResource(R.string.audio_quality_title),
        subtitle = volumeText,
        heightFraction = 0.74f
    ) {
        AudioQualityDetails(
            info = qualityInfo,
            fallbackLabel = qualityLabel
        )
    }

    GlassSheet(
        visible = showQueue,
        onDismiss = onDismissQueue,
        title = stringResource(R.string.queue_title),
        subtitle = if (queue.isEmpty()) {
            null
        } else if (playback.shuffle) {
            stringResource(R.string.queue_count_random, queue.size)
        } else {
            stringResource(R.string.queue_count, queue.size)
        },
        heightFraction = 0.80f
    ) {
        QueueContent(
            queue = queue,
            playNextEnabled = !playback.shuffle,
            onPlayItem = {
                onTick()
                onPlayQueueItem(it)
            },
            onRemoveItem = {
                onStrongTick()
                onRemoveQueueItem(it)
            },
            onPlayNextItem = {
                onStrongTick()
                onPlayNextQueueItem(it)
            },
            onMoveItem = { index, targetIndex ->
                onStrongTick()
                onMoveQueueItem(index, targetIndex)
            }
        )
    }
}
