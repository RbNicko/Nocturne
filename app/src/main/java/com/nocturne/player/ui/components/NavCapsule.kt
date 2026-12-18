package com.nocturne.player.ui.components

import com.nocturne.player.ui.theme.SecondaryAccent

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.nocturne.player.PlaybackUiState
import com.nocturne.player.R
import com.nocturne.player.ui.theme.*

@Stable
class CapsuleScrollState {

    var hiddenPx by mutableFloatStateOf(0f)
        private set

    var heightPx by mutableFloatStateOf(0f)

    val connection = object : NestedScrollConnection {

        override fun onPreScroll(
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (heightPx > 0f) {
                hiddenPx = (hiddenPx - available.y).coerceIn(0f, heightPx)
            }

            return Offset.Zero
        }

        override suspend fun onPostFling(
            consumed: Velocity,
            available: Velocity
        ): Velocity {
            settle()
            return Velocity.Zero
        }
    }

    suspend fun settle() {
        if (heightPx <= 0f) return

        val target = if (hiddenPx > heightPx / 2f) heightPx else 0f

        if (hiddenPx != target) {
            animate(hiddenPx, target) { value, _ ->
                hiddenPx = value
            }
        }
    }

    suspend fun show() {
        if (hiddenPx != 0f) {
            animate(hiddenPx, 0f) { value, _ ->
                hiddenPx = value
            }
        }
    }
}

@Composable
fun rememberCapsuleScrollState(): CapsuleScrollState =
    remember { CapsuleScrollState() }

private val tabIcons: List<ImageVector> = listOf(
    Icons.Filled.Home,
    Icons.Filled.LibraryMusic,
    Icons.Filled.Settings
)

private val tabLabelRes = listOf(
    R.string.tab_home,
    R.string.tab_library,
    R.string.tab_settings
)


@Composable
fun NavCapsule(
    selectedTab: Int,
    onTabClick: (Int) -> Unit,
    scrollState: CapsuleScrollState,
    playback: PlaybackUiState,
    miniPlayerEffect: String,
    positionMs: () -> Long,
    onTogglePlayPause: () -> Unit,
    onPreviousTrack: () -> Unit,
    onNextTrack: () -> Unit,
    onOpenPlayer: () -> Unit,
    onCoverBoundsChanged: (Rect) -> Unit = {},
    onOpenExtended: () -> Unit = {},
    expanded: Boolean = false,
    onCollapseExtended: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    showMiniPlayerBar: Boolean = true,
    freeCapsuleActive: Boolean = false,
    onTabBoundsChanged: (Int, Rect) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {

    val showBar = playback.hasMedia && selectedTab != 0 && showMiniPlayerBar
    val openPlayerLabel = stringResource(R.string.nav_open_player)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { size ->
                scrollState.heightPx = size.height.toFloat()
            }
            .graphicsLayer {
                translationY = scrollState.hiddenPx
            }
            .navigationBarsPadding()
            .padding(
                top = 8.dp,
                bottom = 14.dp
            ),
        contentAlignment = Alignment.Center
    ) {

        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            AnimatedVisibility(
                visible = showBar,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                MorphingMiniPlayer(
                    playback = playback,
                    miniPlayerEffect = miniPlayerEffect,
                    positionMs = positionMs,
                    expanded = expanded,
                    onExpand = onOpenExtended,
                    onCollapse = onCollapseExtended,
                    onOpenPlayer = onOpenPlayer,
                    onTogglePlayPause = onTogglePlayPause,
                    onPreviousTrack = onPreviousTrack,
                    onNextTrack = onNextTrack,
                    onSeek = onSeek,
                    onCoverBoundsChanged = onCoverBoundsChanged
                )

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Row(
                modifier = Modifier
               .liquidGlassSurface(skinCircleShape())
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {

                tabIcons.forEachIndexed { index, icon ->

                    val selected = selectedTab == index

                    val showOrb =
                        index == 0 && selectedTab == 0 && playback.hasMedia && !freeCapsuleActive

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .onGloballyPositioned { coordinates ->
                                onTabBoundsChanged(index, coordinates.boundsInRoot())
                            }
                           .pointerInput(showOrb) {
                               if (showOrb) {
                                   var horizontalDrag = 0f
                                   var actionTriggered = false
                                   detectDragGesturesAfterLongPress(
                                       onDragStart = {
                                           horizontalDrag = 0f
                                           actionTriggered = false
                                       },
                                       onDragEnd = {
                                           if (!actionTriggered) onTogglePlayPause()
                                       },
                                       onDragCancel = {},
                                       onDrag = { change, dragAmount ->
                                           change.consume()
                                           horizontalDrag += dragAmount.x
                                           val swipeThreshold = 36.dp.toPx()
                                           if (!actionTriggered && horizontalDrag <= -swipeThreshold) {
                                               onPreviousTrack()
                                               actionTriggered = true
                                           } else if (!actionTriggered && horizontalDrag >= swipeThreshold) {
                                               onNextTrack()
                                               actionTriggered = true
                                           }
                                       }
                                   )
                               }
                           }
                           .then(
                               if (showOrb) {
                                   Modifier
                                       .semantics {
                                           contentDescription = openPlayerLabel
                                       }
                                       .clickable(
                                           interactionSource = null,
                                           indication = null,
                                           role = Role.Button,
                                           onClick = onOpenPlayer
                                       )
                               } else {
                                   Modifier.clickable(
                                       interactionSource = null,
                                       indication = null,
                                       role = Role.Tab,
                                       onClick = { onTabClick(index) }
                                   )
                               }
                           ),
                        contentAlignment = Alignment.Center
                    ) {

                        if (showOrb) {
                            NowPlayingOrb(
                                artworkUri = playback.artworkUri,
                                isPlaying = playback.isPlaying,
                                progress = {
                                    if (playback.durationMs > 0L) {
                                        positionMs().toFloat() /
                                            playback.durationMs
                                    } else {
                                        0f
                                    }
                                },
                                onBoundsChanged = onCoverBoundsChanged,
                                modifier = Modifier.size(48.dp)
                            )
                        } else {
                            Icon(
                                imageVector = skinIcon(icon),
                                contentDescription = stringResource(tabLabelRes[index]),
                                tint = if (selected) SecondaryAccent else TextSecondary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
