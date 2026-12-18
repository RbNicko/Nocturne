package com.nocturne.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.ui.theme.*

@Composable
fun SongItem(
    title: String,
    artist: String,
    symbol: String,
    artworkUri: Uri? = null,
    onClick: () -> Unit = {},
    format: String? = null,
    isFavorite: Boolean? = null,
    onFavoriteClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null
) {

    val thumbShape = skinShape(13.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(thumbShape)
                .background(SurfaceDark)
                .skinPanel(thumbShape),
            contentAlignment = Alignment.Center
        ) {

            val symbolText: @Composable () -> Unit = {
                Text(
                    text = symbol,
                    color = Accent,
                    fontSize = 25.sp
                )
            }

            if (artworkUri != null) {
                AlbumArt(
                    artworkUri = artworkUri,
                    modifier = Modifier.fillMaxSize(),
                    placeholder = symbolText
                )
            } else {
                symbolText()
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = artist,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (format != null) {
                Text(
                    text = format.uppercase(),
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }
        }

        if (isFavorite != null && onFavoriteClick != null) {
            IconButton(
                onClick = onFavoriteClick
            ) {
                Icon(
                    imageVector = if (isFavorite) {
                        skinIcon(Icons.Filled.Favorite)
                    } else {
                        skinIcon(Icons.Filled.FavoriteBorder)
                    },
                    contentDescription = if (isFavorite) {
                        stringResource(R.string.favorite_remove)
                    } else {
                        stringResource(R.string.favorite_add)
                    },
                    tint = if (isFavorite) Accent else TextSecondary
                )
            }
        }

        IconButton(
            onClick = { onMoreClick?.invoke() }
        ) {
            Icon(
                imageVector = skinIcon(Icons.Filled.MoreVert),
                contentDescription = stringResource(R.string.action_more_options),
                tint = TextSecondary
            )
        }
    }
}