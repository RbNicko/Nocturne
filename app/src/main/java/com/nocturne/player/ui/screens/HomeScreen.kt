package com.nocturne.player.ui.screens

import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.data.RankedTrack
import com.nocturne.player.data.AlbumInfo
import com.nocturne.player.data.ArtistInfo
import com.nocturne.player.ui.theme.*
import java.util.Calendar

@Composable
fun HomeScreen(
    topTracks: List<RankedTrack>,
    recentTracks: List<com.nocturne.player.data.AudioTrack>,
    onRecentTrackClick: (List<com.nocturne.player.data.AudioTrack>, Int) -> Unit,
    albums: List<AlbumInfo>,
    artists: List<ArtistInfo>,
    onAlbumClick: (AlbumInfo) -> Unit,
    onArtistClick: (ArtistInfo) -> Unit,
    selectedTopPeriod: Int,
    onTopPeriodChange: (Int) -> Unit,
    isTopLoading: Boolean,
    selectedPlaybackPeriod: Int,
    playbackTimeDistribution: List<Int>,
    onPlaybackPeriodChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {

    val currentHour = Calendar.getInstance()
        .get(Calendar.HOUR_OF_DAY)

    val greeting = when (currentHour) {
        in 5..11 -> stringResource(R.string.greeting_morning)
        in 12..18 -> stringResource(R.string.greeting_afternoon)
        else -> stringResource(R.string.greeting_evening)
    }

    val periods = listOf(
        stringResource(R.string.period_day),
        stringResource(R.string.period_week),
        stringResource(R.string.period_month),
        stringResource(R.string.period_year),
        stringResource(R.string.period_all)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
            contentPadding = PaddingValues(
            top = 28.dp,
            bottom = 28.dp
        )
    ) {

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        color = TextPrimary,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )

                    Text(
                        text = stringResource(R.string.app_tagline),
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(SurfaceDark, skinCircleShape())
                        .skinPanel(skinCircleShape()),
                    contentAlignment = Alignment.Center
                ) {
                   androidx.compose.material3.Icon(
                       imageVector = skinIcon(androidx.compose.material.icons.Icons.Filled.DarkMode),
                       contentDescription = null,
                       tint = Accent,
                       modifier = Modifier.size(25.dp)
                   )
                }
            }

            Spacer(modifier = Modifier.height(42.dp))

            Text(
                text = greeting,
                color = TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(34.dp))
        }

        item {
            RecentTracksSection(
                tracks = recentTracks,
                onTrackClick = onRecentTrackClick
            )
        }

        item {
            Text(
                text = stringResource(R.string.home_top_15),
                color = TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                periods.forEachIndexed { index, period ->

                    val isSelected = selectedTopPeriod == index

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(skinShape(10.dp))
                            .background(
                                if (isSelected) SurfaceDark
                                else androidx.compose.ui.graphics.Color.Transparent
                            )
                            .skinPanel(skinShape(10.dp))
                            .selectable(
                                selected = isSelected,
                                role = Role.Tab,
                                onClick = { onTopPeriodChange(index) }
                            )
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(
                                horizontal = if (isPixelSkin) 4.dp else 0.dp,
                                vertical = 4.dp
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period,
                            color = if (isSelected) Accent else TextSecondary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

           BoxWithConstraints(
               modifier = Modifier
                   .fillMaxWidth()
                   .height(176.dp)
           ) {
               val cardWidth = (maxWidth - 16.dp) / 3

               when {
                   isTopLoading -> {
                       LazyRow(
                           horizontalArrangement = Arrangement.spacedBy(8.dp)
                       ) {
                           items(3) {
                               TopTrackCardPlaceholder(cardWidth = cardWidth)
                           }
                       }
                   }

                   topTracks.isEmpty() -> {
                       Box(
                           modifier = Modifier.fillMaxSize(),
                           contentAlignment = Alignment.CenterStart
                       ) {
                           Text(
                               text = stringResource(R.string.home_no_plays),
                               color = TextSecondary,
                               fontSize = 12.sp
                           )
                       }
                   }

                   else -> {
                       LazyRow(
                           horizontalArrangement = Arrangement.spacedBy(8.dp)
                       ) {
                           itemsIndexed(
                               items = topTracks,
                               key = { _, rankedTrack -> rankedTrack.track.id }
                           ) { index, rankedTrack ->
                               TopTrackCard(
                                   rankedTrack = rankedTrack,
                                   rank = index + 1,
                                   cardWidth = cardWidth
                               )
                           }
                       }
                   }
               }
           }

            Spacer(modifier = Modifier.height(34.dp))
        }

        item {
            HomeAlbumsSection(
                albums = albums,
                onAlbumClick = onAlbumClick
            )
        }

        item {
            HomeArtistsSection(
                artists = artists,
                onArtistClick = onArtistClick
            )
        }

        item {
            PlaybackTimeSection(
                selectedPeriod = selectedPlaybackPeriod,
                counts = playbackTimeDistribution,
                onPeriodChange = onPlaybackPeriodChange
            )
        }
    }
}
