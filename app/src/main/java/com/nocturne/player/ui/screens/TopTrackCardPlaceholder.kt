package com.nocturne.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nocturne.player.ui.theme.SurfaceDark
import com.nocturne.player.ui.theme.isPixelSkin
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape

@Composable
internal fun TopTrackCardPlaceholder(cardWidth: Dp) {
    Column(
        modifier = Modifier
            .width(cardWidth)
            .height(176.dp)
            .clip(skinShape(14.dp))
            .background(SurfaceDark)
            .skinPanel(skinShape(14.dp))
            .padding(
                horizontal = if (isPixelSkin) 12.dp else 10.dp,
                vertical = 10.dp
            )
    ) {
        val shimmerBlock = Color.White.copy(alpha = 0.09f)

        Spacer(
            modifier = Modifier
                .width(28.dp)
                .height(14.dp)
                .clip(skinShape(4.dp))
                .background(shimmerBlock)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Spacer(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .height(12.dp)
                .clip(skinShape(4.dp))
                .background(shimmerBlock)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Spacer(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(12.dp)
                .clip(skinShape(4.dp))
                .background(shimmerBlock)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Spacer(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(10.dp)
                .clip(skinShape(4.dp))
                .background(shimmerBlock)
        )
        Spacer(modifier = Modifier.weight(1f))
        Spacer(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(9.dp)
                .clip(skinShape(4.dp))
                .background(shimmerBlock)
        )
    }
}
