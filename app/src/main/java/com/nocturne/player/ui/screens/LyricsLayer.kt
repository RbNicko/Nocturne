package com.nocturne.player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.components.LyricsOverlay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationMode
import com.nocturne.player.lyrics.animation.LyricsAnimationResolver


@Composable
internal fun ImmersiveLyricsLayer(
    visible: Boolean,
    state: LyricsUiState,
    lyricsAnimationSettings: LyricsAnimationSettings,
    positionMs: () -> Long,
    isPlaying: Boolean,
    seekRevision: Int,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        LyricsOverlay(
            state = state,
            positionMs = positionMs,
            isPlaying = isPlaying,
            onSeek = onSeek,
            seekRevision = seekRevision,
            onRetry = onRetry,
            onDismiss = onDismiss,
            activeLineOffsetFraction = 0.20f,
            lyricsAnimationSettings = lyricsAnimationSettings,
            animationMode = LyricsAnimationMode.FULLSCREEN,
            modifier = Modifier.fillMaxSize()
        )
    }
}
