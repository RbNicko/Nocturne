package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.RankedTrack
import com.nocturne.player.ui.components.AlbumArt
import com.nocturne.player.ui.components.UnderwaterArtworkMask
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.SurfaceDark
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.isPixelSkin
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape

@Composable
internal fun TopTrackCard(
    rankedTrack: RankedTrack,
    rank: Int,
    cardWidth: Dp
) {
    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(176.dp)
            .clip(skinShape(14.dp))
            .background(SurfaceDark)
            .skinPanel(skinShape(14.dp))
    ) {
        AlbumArt(
            artworkUri = rankedTrack.track.uri,
            modifier = Modifier.fillMaxSize(),
            sizePx = 448,
            fullQuality = true
        )

        UnderwaterArtworkMask(
            seed = rank,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.52f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isPixelSkin) 12.dp else 10.dp,
                    vertical = 10.dp
                )
        ) {
            Text(
                text = "#$rank",
                color = Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = rankedTrack.track.title,
                modifier = Modifier.height(36.dp),
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = rankedTrack.track.artist,
                color = TextSecondary,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.top_track_plays, rankedTrack.playCount),
                color = Accent,
                fontSize = 9.sp
            )
        }
    }
}
