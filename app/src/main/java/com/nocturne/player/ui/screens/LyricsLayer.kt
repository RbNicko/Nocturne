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

@Composable
internal fun ImmersiveLyricsLayer(
    visible: Boolean,
    state: LyricsUiState,
    positionMs: () -> Long,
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
            onSeek = onSeek,
            onRetry = onRetry,
            onDismiss = onDismiss,
            activeLineOffsetFraction = 0.20f,
            modifier = Modifier.fillMaxSize()
        )
    }
}
