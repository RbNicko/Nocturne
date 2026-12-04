package com.nocturne.player.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.QueueItem
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Cola de reproducción: la canción que suena y las que vienen después,
 * en el orden en que sonarán (respeta el modo aleatorio).
 * [queue] trae primero la canción actual.
 *
 * Gestos sobre cada canción de "A continuación":
 * - De derecha a izquierda: la quita de la cola.
 * - De izquierda a derecha: la reproduce justo después de la actual
 *   (solo si [playNextEnabled]; con el modo aleatorio no se puede).
 */
@Composable
fun QueueContent(
    queue: List<QueueItem>,
    playNextEnabled: Boolean,
    onPlayItem: (Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onPlayNextItem: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val current = queue.firstOrNull()
    val upcoming = if (queue.size > 1) queue.drop(1) else emptyList()

    // Claves estables para cada fila (una misma canción puede estar varias
    // veces). Así, al quitar una canción, las demás conservan su estado.
    val keyed = remember(upcoming) {
        val counts = HashMap<String, Int>()

        upcoming.map { item ->
            val number = (counts[item.mediaId] ?: 0) + 1
            counts[item.mediaId] = number

            item to "${item.mediaId}#$number"
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
    ) {

        if (current != null) {
            item {
                SectionLabel("REPRODUCIENDO AHORA")
            }

            item(key = "current") {
                QueueRow(
                    item = current,
                    highlighted = true,
                    onClick = { }
                )
            }
        }

        item {
            SectionLabel(
                if (upcoming.isEmpty()) {
                    "A CONTINUACIÓN"
                } else {
                    "A CONTINUACIÓN · ${upcoming.size}"
                }
            )
        }

        if (upcoming.isEmpty()) {
            item {
                Text(
                    text = "No hay más canciones en la cola.",
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        } else {
            item {
                Text(
                    text = if (playNextEnabled) {
                        "Desliza a la izquierda para quitar, o a la derecha " +
                            "para reproducir después de la actual."
                    } else {
                        "Desliza a la izquierda para quitar. Con el modo " +
                            "aleatorio no se puede reordenar."
                    },
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                )
            }

            items(
                items = keyed,
                key = { it.second }
            ) { (item, _) ->
                SwipeableQueueRow(
                    playNextEnabled = playNextEnabled,
                    onRemove = { onRemoveItem(item.index) },
                    onPlayNext = { onPlayNextItem(item.index) },
                    modifier = Modifier.animateItem()
                ) {
                    QueueRow(
                        item = item,
                        highlighted = false,
                        onClick = { onPlayItem(item.index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = TextSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(start = 8.dp, top = 14.dp, bottom = 6.dp)
    )
}

/**
 * Fila que se desliza hacia los lados y muestra detrás la acción
 * correspondiente. Al soltar pasado cierto punto se ejecuta la acción;
 * si no, la fila vuelve a su sitio.
 */
@Composable
private fun SwipeableQueueRow(
    playNextEnabled: Boolean,
    onRemove: () -> Unit,
    onPlayNext: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var widthPx by remember { mutableIntStateOf(1) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var thresholdReached by remember { mutableStateOf(false) }

    val dragState = rememberDraggableState { delta ->
        val min = -widthPx.toFloat()
        val max = if (playNextEnabled) widthPx * 0.5f else 0f

        dragX = (dragX + delta).coerceIn(min, max)

        // Una vibración leve al llegar al punto en que se activa la acción.
        val reached = abs(dragX) > widthPx * 0.30f

        if (reached && !thresholdReached) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        thresholdReached = reached
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
    ) {

        // Fondo con la acción (solo mientras se desliza).
        if (dragX != 0f) {
            val removing = dragX < 0f

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (removing) {
                            Color(0xFF9B2C2C)
                        } else {
                            Accent.copy(alpha = 0.85f)
                        }
                    )
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (removing) {
                    Arrangement.End
                } else {
                    Arrangement.Start
                }
            ) {
                if (!removing) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = if (removing) "Quitar" else "Reproducir después",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                if (removing) {
                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(dragX.roundToInt(), 0) }
                .clip(RoundedCornerShape(14.dp))
                // Mientras se desliza, la fila se vuelve opaca para tapar
                // el fondo de la acción; en reposo es transparente.
                .background(
                    if (dragX != 0f) Color(0xFF1B1720) else Color.Transparent
                )
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        val removeDistance = widthPx * 0.35f
                        val playNextDistance = widthPx * 0.30f

                        val remove = dragX < 0f &&
                            (dragX < -removeDistance || velocity < -1600f)

                        val playNext = playNextEnabled && dragX > 0f &&
                            (dragX > playNextDistance || velocity > 1600f)

                        thresholdReached = false

                        when {
                            remove -> {
                                // Sale por la izquierda y se quita de la cola.
                                animate(
                                    initialValue = dragX,
                                    targetValue = -widthPx.toFloat(),
                                    animationSpec = tween(durationMillis = 150)
                                ) { value, _ -> dragX = value }

                                onRemove()
                            }

                            playNext -> {
                                onPlayNext()

                                animate(
                                    initialValue = dragX,
                                    targetValue = 0f,
                                    animationSpec = spring()
                                ) { value, _ -> dragX = value }
                            }

                            else -> {
                                animate(
                                    initialValue = dragX,
                                    targetValue = 0f,
                                    animationSpec = spring()
                                ) { value, _ -> dragX = value }
                            }
                        }
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
private fun QueueRow(
    item: QueueItem,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (highlighted) {
                    Color.White.copy(alpha = 0.07f)
                } else {
                    Color.Transparent
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        AlbumArt(
            artworkUri = item.uri,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            placeholder = {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = item.title,
                color = if (highlighted) Accent else TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = item.artist,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (highlighted) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "Reproduciendo",
                tint = Accent,
                modifier = Modifier.padding(end = 8.dp)
            )
        } else if (item.durationMs > 0L) {
            Text(
                text = formatDuration(item.durationMs),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)

    return "${totalSeconds / 60L}:${(totalSeconds % 60L).toString().padStart(2, '0')}"
}