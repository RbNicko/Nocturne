package com.nocturne.player.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.QueueItem
import com.nocturne.player.R
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.isPixelSkin
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinSoftFill
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QueueContent(
    queue: List<QueueItem>,
    playNextEnabled: Boolean,
    onPlayItem: (Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onPlayNextItem: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val current = queue.firstOrNull()
    val upcoming = if (queue.size > 1) queue.drop(1) else emptyList()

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
                SectionLabel(stringResource(R.string.queue_playing_now))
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
                    stringResource(R.string.queue_up_next)
                } else {
                    stringResource(R.string.queue_up_next_count, upcoming.size)
                }
            )
        }

        if (upcoming.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.queue_empty),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
        } else {
            item {
                Text(
                    text = if (playNextEnabled) {
                        stringResource(R.string.queue_swipe_hint)
                    } else {
                        stringResource(R.string.queue_swipe_hint_random)
                    },
                    color = TextSecondary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                )
            }

            itemsIndexed(
                items = keyed,
                key = { _, pair -> pair.second }
            ) { position, (item, _) ->
                val previous = upcoming.getOrNull(position - 1)
                val next = upcoming.getOrNull(position + 1)

                SwipeableQueueRow(
                    playNextEnabled = playNextEnabled,
                    onRemove = { onRemoveItem(item.index) },
                    onPlayNext = { onPlayNextItem(item.index) },
                    modifier = Modifier.animateItem()
                ) {
                    QueueRow(
                        item = item,
                        highlighted = false,
                        onClick = { onPlayItem(item.index) },
                        onMoveUp = if (playNextEnabled && previous != null) {
                            { onMoveItem(item.index, previous.index) }
                        } else {
                            null
                        },
                        onMoveDown = if (playNextEnabled && next != null) {
                            { onMoveItem(item.index, next.index) }
                        } else {
                            null
                        }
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

        if (dragX != 0f) {
            val removing = dragX < 0f

            Row(
                modifier = Modifier
                    .matchParentSize()
                    .clip(skinShape(14.dp))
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
                        imageVector = skinIcon(Icons.Filled.SkipNext),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))
                }

                Text(
                    text = if (removing) {
                        stringResource(R.string.action_remove)
                    } else {
                        stringResource(R.string.action_play_next)
                    },
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )

                if (removing) {
                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = skinIcon(Icons.Filled.Delete),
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
                .clip(skinShape(14.dp))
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
    onClick: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    val playingContentDescription = stringResource(R.string.queue_playing)
    val rowShape = skinShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(rowShape)
            .background(
                if (highlighted) {
                    if (isPixelSkin) skinSoftFill else Color.White.copy(alpha = 0.07f)
                } else {
                    Color.Transparent
                }
            )
            .skinPanel(rowShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        AlbumArt(
            artworkUri = item.uri,
            modifier = Modifier
                .size(46.dp)
                .clip(skinShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .skinPanel(skinShape(10.dp)),
            placeholder = {
                Icon(
                    imageVector = skinIcon(Icons.Filled.MusicNote),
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
            if (isPixelSkin) {
                PlayingEqualizer(
                    color = Accent,
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .semantics {
                            contentDescription = playingContentDescription
                        }
                )
            } else {
                Icon(
                    imageVector = skinIcon(Icons.Filled.GraphicEq),
                    contentDescription = playingContentDescription,
                    tint = Accent,
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        } else if (item.durationMs > 0L) {
            Text(
                text = formatDuration(item.durationMs),
                color = TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(end = 4.dp)
            )
        }

        if (onMoveUp != null || onMoveDown != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onMoveUp?.invoke() },
                    enabled = onMoveUp != null,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = skinIcon(Icons.Filled.KeyboardArrowUp),
                        contentDescription = stringResource(R.string.queue_move_up),
                        tint = if (onMoveUp != null) {
                            TextSecondary
                        } else {
                            TextSecondary.copy(alpha = 0.25f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = { onMoveDown?.invoke() },
                    enabled = onMoveDown != null,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = skinIcon(Icons.Filled.KeyboardArrowDown),
                        contentDescription = stringResource(R.string.queue_move_down),
                        tint = if (onMoveDown != null) {
                            TextSecondary
                        } else {
                            TextSecondary.copy(alpha = 0.25f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayingEqualizer(
    color: Color,
    modifier: Modifier = Modifier
) {
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = withFrameNanos { it }

        while (true) {
            val now = withFrameNanos { it }
            time += (now - last) / 1_000_000_000f
            last = now
        }
    }

    Canvas(
        modifier = modifier.size(width = 22.dp, height = 18.dp)
    ) {
        val block = 3.dp.toPx()
        val step = 6.dp.toPx()
        val quantized = (time * 8f).toInt() / 8f
        val bottom = size.height
        var x = (size.width - step * 3f) / 2f + block / 2f

        repeat(3) { index ->
            val wave = sin(quantized * 5.2f + index * 1.7f)
            val level = ((wave + 1f) / 2f * 3.4f).toInt().coerceIn(1, 4)

            for (slot in 0 until level) {
                val top = bottom - (slot + 1) * (block + 1.dp.toPx())
                drawRect(
                    color = color,
                    topLeft = Offset(x, top),
                    size = Size(block, block)
                )
            }

            x += step
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)

    return "${totalSeconds / 60L}:${(totalSeconds % 60L).toString().padStart(2, '0')}"
}