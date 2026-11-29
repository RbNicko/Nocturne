package com.nocturne.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.QueueItem
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary

/**
 * Cola de reproducción: la canción que suena y las que vienen después,
 * en el orden en que sonarán (respeta el modo aleatorio).
 * [queue] trae primero la canción actual.
 */
@Composable
fun QueueContent(
    queue: List<QueueItem>,
    onPlayItem: (Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val current = queue.firstOrNull()
    val upcoming = if (queue.size > 1) queue.drop(1) else emptyList()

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
                    onClick = { },
                    onRemove = null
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
            items(
                items = upcoming,
                key = { it.index }
            ) { item ->
                QueueRow(
                    item = item,
                    highlighted = false,
                    onClick = { onPlayItem(item.index) },
                    onRemove = { onRemoveItem(item.index) }
                )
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

@Composable
private fun QueueRow(
    item: QueueItem,
    highlighted: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (highlighted) Color.White.copy(alpha = 0.07f) else Color.Transparent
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
        } else {
            if (item.durationMs > 0L) {
                Text(
                    text = formatDuration(item.durationMs),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }

            if (onRemove != null) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Quitar de la cola",
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)

    return "${totalSeconds / 60L}:${(totalSeconds % 60L).toString().padStart(2, '0')}"
}