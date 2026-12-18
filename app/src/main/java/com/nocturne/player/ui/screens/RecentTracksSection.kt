package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.AudioTrack
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.theme.SurfaceDark
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape

@Composable
internal fun RecentTracksSection(
    tracks: List<AudioTrack>,
    onTrackClick: (List<AudioTrack>, Int) -> Unit
) {
    val recentTracks = remember(tracks) { tracks.take(20) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.recent_tracks_title),
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (recentTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(134.dp)
            ) {
                Text(
                    text = stringResource(R.string.recent_tracks_empty),
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyRow(
                modifier = Modifier.height(134.dp),
                contentPadding = PaddingValues(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = recentTracks,
                    key = { _, track -> track.id }
                ) { index, track ->
                    RecentTrackCover(
                        track = track,
                        onClick = { onTrackClick(recentTracks, index) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(34.dp))
    }
}

@Composable
private fun RecentTrackCover(
    track: AudioTrack,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.width(112.dp)) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(skinShape(12.dp))
                .background(SurfaceDark)
                .skinPanel(skinShape(12.dp))
                .clickable(onClick = onClick)
        ) {
            AlbumArt(
                artworkUri = track.uri,
                modifier = Modifier.fillMaxSize(),
                sizePx = 448,
                fullQuality = true
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = track.title,
            modifier = Modifier.fillMaxWidth(),
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
