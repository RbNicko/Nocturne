package com.nocturne.player.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.data.LyricLine
import com.nocturne.player.data.Lyrics
import com.nocturne.player.data.LyricsUiState
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextSecondary
import kotlin.math.max

/**
 * Contenido de la hoja de letras.
 * Si la letra está sincronizada, la línea actual se resalta y la lista
 * se desplaza sola; tocar una línea salta a ese momento de la canción.
 */
@Composable
fun LyricsContent(
    state: LyricsUiState,
    positionMs: () -> Long,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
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

            if (lyrics.isSynced) {
                SyncedLyrics(
                    lyrics = lyrics,
                    positionMs = positionMs,
                    onSeek = onSeek,
                    modifier = modifier
                )
            } else {
                PlainLyrics(
                    lyrics = lyrics,
                    modifier = modifier
                )
            }
        }
    }
}

@Composable
private fun SyncedLyrics(
    lyrics: Lyrics,
    positionMs: () -> Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = lyrics.synced
    val listState = rememberLazyListState()

    // Línea que suena ahora; solo cambia (y recompone) al pasar de línea.
    val currentIndex by remember(lines) {
        derivedStateOf {
            val position = positionMs()
            lines.indexOfLast { it.timeMs <= position }
        }
    }

    // La lista sigue a la letra, salvo que el usuario la esté moviendo.
    LaunchedEffect(currentIndex) {
        if (currentIndex >= 0 && !listState.isScrollInProgress) {
            listState.animateScrollToItem(max(currentIndex - 2, 0))
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 12.dp,
            bottom = 120.dp
        )
    ) {
        itemsIndexed(lines) { index, line ->
            LyricRow(
                line = line,
                active = index == currentIndex,
                onClick = { onSeek(line.timeMs) }
            )
        }

        item {
            Text(
                text = "Letra: ${lyrics.source}",
                color = TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        }
    }
}

@Composable
private fun LyricRow(
    line: LyricLine,
    active: Boolean,
    onClick: () -> Unit
) {
    val color by animateColorAsState(
        targetValue = if (active) Color.White else Color.White.copy(alpha = 0.40f),
        animationSpec = tween(durationMillis = 250),
        label = "lyricColor"
    )

    Text(
        text = line.text.ifBlank { "♪" },
        color = color,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    )
}

@Composable
private fun PlainLyrics(
    lyrics: Lyrics,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 120.dp)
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