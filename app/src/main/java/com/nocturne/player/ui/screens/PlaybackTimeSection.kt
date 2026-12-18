package com.nocturne.player.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nocturne.player.R
import com.nocturne.player.ui.theme.*

@Composable
internal fun PlaybackTimeSection(
    selectedPeriod: Int,
    counts: List<Int>,
    onPeriodChange: (Int) -> Unit
) {
    val periods = listOf(
        stringResource(R.string.period_day),
        stringResource(R.string.period_week),
        stringResource(R.string.period_month),
        stringResource(R.string.period_year)
    )
    val labels = when (selectedPeriod) {
        0 -> List(24) { hour -> if (hour % 4 == 0) hour.toString().padStart(2, '0') else "" }
        1 -> listOf("L", "M", "X", "J", "V", "S", "D")
        2 -> listOf("1ª", "2ª", "3ª", "4ª", "5ª")
        else -> listOf("E", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.playback_time_title),
            color = TextSecondary,
            fontSize = 11.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            letterSpacing = 2.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            periods.forEachIndexed { index, label ->
                val tabShape = skinShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(tabShape)
                        .background(if (index == selectedPeriod) SurfaceDark else Color.Transparent)
                        .then(
                            if (isPixelSkin && index == selectedPeriod) {
                                Modifier.skinPanel(tabShape)
                            } else {
                                Modifier
                            }
                        )
                        .selectable(
                            selected = index == selectedPeriod,
                            role = Role.Tab,
                            onClick = { onPeriodChange(index) }
                        )
                        .defaultMinSize(minHeight = 48.dp)
                        .padding(
                            horizontal = if (isPixelSkin) 4.dp else 0.dp,
                            vertical = 4.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (index == selectedPeriod) Accent else TextSecondary,
                        fontSize = 9.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        val maxCount = counts.maxOrNull()?.coerceAtLeast(1) ?: 1
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            val chartBottom = size.height - 1.dp.toPx()
            val chartTop = 4.dp.toPx()
            val chartHeight = chartBottom - chartTop
            val slotWidth = size.width / counts.size.coerceAtLeast(1)
            val barWidth = (slotWidth * 0.58f).coerceAtLeast(2.dp.toPx())

            for (line in 0..3) {
                val y = chartTop + chartHeight * line / 3f
                drawLine(
                    color = TextSecondary.copy(alpha = 0.16f),
                    start = androidx.compose.ui.geometry.Offset(0f, y),
                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            counts.forEachIndexed { index, count ->
                val barHeight = chartHeight * count / maxCount.toFloat()
                val left = slotWidth * index + (slotWidth - barWidth) / 2f
                drawRect(
                    color = Accent.copy(alpha = if (count == 0) 0.18f else 0.88f),
                    topLeft = androidx.compose.ui.geometry.Offset(left, chartBottom - barHeight),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight.coerceAtLeast(1.dp.toPx()))
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    color = TextSecondary,
                    fontSize = if (selectedPeriod == 0) 8.sp else 10.sp,
                    maxLines = 1,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
        if (counts.all { it == 0 }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.home_no_plays), color = TextSecondary, fontSize = 11.sp)
            }
        }
        Spacer(modifier = Modifier.height(34.dp))
    }
}
