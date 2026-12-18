package com.nocturne.player.ui.screens

import android.graphics.Color as AndroidColor
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nocturne.player.R
import com.nocturne.player.ui.theme.Accent
import com.nocturne.player.ui.theme.TextPrimary
import com.nocturne.player.ui.theme.TextSecondary
import com.nocturne.player.ui.theme.isPixelSkin
import com.nocturne.player.ui.theme.skinCircleShape
import com.nocturne.player.ui.theme.skinIcon
import com.nocturne.player.ui.theme.skinPanel
import com.nocturne.player.ui.theme.skinShape
import com.nocturne.player.ui.theme.skinSoftFill
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private data class AccentPreset(@StringRes val nameRes: Int, val argb: Int)

private val accentPresets = listOf(
    AccentPreset(R.string.color_red, 0xFFE53935.toInt()),
    AccentPreset(R.string.color_orange, 0xFFFB8C00.toInt()),
    AccentPreset(R.string.color_yellow, 0xFFFDD835.toInt()),
    AccentPreset(R.string.color_green, 0xFF43A047.toInt()),
    AccentPreset(R.string.color_blue, 0xFF1E88E5.toInt()),
    AccentPreset(R.string.color_indigo, 0xFF3949AB.toInt()),
    AccentPreset(R.string.color_violet, 0xFF8E24AA.toInt()),
    AccentPreset(R.string.color_pink, 0xFFE91E63.toInt())
)

@Composable
internal fun AccentColorDialog(
    initialPrimaryColorArgb: Int,
    initialSecondaryColorArgb: Int,
    useCoverPalette: Boolean,
    onDismiss: () -> Unit,
    onUseCoverPaletteChange: (Boolean) -> Unit,
    onPrimaryConfirm: (Int) -> Unit,
    onSecondaryConfirm: (Int) -> Unit
) {
    var editingSecondary by remember { mutableStateOf(false) }
    var coverPaletteSelected by remember { mutableStateOf(useCoverPalette) }
    var draftColor by remember {
        mutableIntStateOf(initialPrimaryColorArgb)
    }
    val draftComposeColor = Color(draftColor)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .skinPanel(skinShape(26.dp)),
            shape = skinShape(26.dp),
            color = Color(0xF516151B),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.accent_palette_title),
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = if (isPixelSkin) TextAlign.Center else null
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = if (editingSecondary) {
                        stringResource(R.string.accent_choose_secondary)
                    } else {
                        stringResource(R.string.accent_choose_primary)
                    },
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = if (isPixelSkin) TextAlign.Center else null
                )
                Spacer(modifier = Modifier.height(16.dp))

                CoverPaletteOption(
                    selected = coverPaletteSelected,
                    onToggle = { coverPaletteSelected = !coverPaletteSelected }
                )

                Spacer(modifier = Modifier.height(16.dp))

                HueColorWheel(
                    selectedColor = draftComposeColor,
                    onColorSelected = {
                        draftColor = it
                        coverPaletteSelected = false
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.accent_presets),
                    modifier = Modifier.fillMaxWidth(),
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(accentPresets, key = { it.nameRes }) { preset ->
                        PresetSwatch(
                            name = stringResource(preset.nameRes),
                            color = Color(preset.argb),
                            selected = !coverPaletteSelected && draftColor == preset.argb,
                            onClick = {
                                draftColor = preset.argb
                                coverPaletteSelected = false
                            }
                        )
                    }
                    item {
                        PresetSwatch(
                            name = "Nocturne",
                            color = Color(0xFFB69CFF),
                            selected = !coverPaletteSelected && draftColor == 0xFFB69CFF.toInt(),
                            onClick = {
                                draftColor = 0xFFB69CFF.toInt()
                                coverPaletteSelected = false
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    ) {
                        Text(stringResource(R.string.action_cancel), color = TextSecondary)
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (coverPaletteSelected) {
                                onUseCoverPaletteChange(true)
                                onDismiss()
                            } else if (editingSecondary) {
                                onSecondaryConfirm(draftColor)
                            } else {
                                onUseCoverPaletteChange(false)
                                onPrimaryConfirm(draftColor)
                                draftColor = initialSecondaryColorArgb
                                editingSecondary = true
                            }
                        },
                        shape = if (isPixelSkin) skinShape(12.dp) else ButtonDefaults.shape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (coverPaletteSelected) Accent else draftComposeColor,
                            contentColor = Color.White
                        )
                    ) {
                        Text(stringResource(R.string.action_accept))
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverPaletteOption(
    selected: Boolean,
    onToggle: () -> Unit
) {
    val accent = Accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(skinShape(16.dp))
            .background(skinSoftFill)
            .skinPanel(skinShape(16.dp))
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                onValueChange = { onToggle() }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(skinCircleShape())
                .background(if (selected) accent else Color.Transparent)
                .border(
                    width = 1.5.dp,
                    color = if (selected) accent else TextSecondary,
                    shape = skinCircleShape()
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = skinIcon(Icons.Filled.Check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.accent_use_cover_title),
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = stringResource(R.string.accent_use_cover_subtitle),
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun PresetSwatch(
    name: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(skinCircleShape())
                .background(color)
                .skinPanel(skinCircleShape()),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = skinIcon(Icons.Filled.Check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(name, color = TextSecondary, fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun HueColorWheel(
    selectedColor: Color,
    onColorSelected: (Int) -> Unit
) {
    val hsv = remember(selectedColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(selectedColor.toArgb(), it) }
    }

    val pickColor: (Offset, IntSize) -> Unit = { point, size ->
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        val center = Offset(width / 2f, height / 2f)
        val dx = point.x - center.x
        val dy = point.y - center.y
        val radius = min(width, height) / 2f
        val distance = kotlin.math.sqrt(dx * dx + dy * dy)
        if (distance <= radius) {
            val degrees = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
            val hue = (degrees + 360f) % 360f
            val saturation = (distance / radius).coerceIn(0.08f, 1f)
            onColorSelected(Color.hsv(hue, saturation, 0.96f).toArgb())
        }
    }

    Canvas(
        modifier = Modifier
            .size(188.dp)
            .pointerInput(onColorSelected) {
                detectTapGestures(
                    onTap = { point: Offset -> pickColor(point, size) }
                )
            }
            .pointerInput(onColorSelected) {
                detectDragGestures(
                    onDragStart = { point -> pickColor(point, size) },
                    onDrag = { change, _ ->
                        change.consume()
                        pickColor(change.position, size)
                    }
                )
            }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) / 2f
        drawCircle(
            brush = Brush.sweepGradient(
                colors = List(13) { index -> Color.hsv(index * 30f, 1f, 1f) }
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.96f), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        val hueRadians = Math.toRadians(hsv[0].toDouble())
        val selectionRadius = radius * hsv[1]
        val marker = Offset(
            center.x + cos(hueRadians).toFloat() * selectionRadius,
            center.y + sin(hueRadians).toFloat() * selectionRadius
        )
        drawCircle(Color.White, radius = 11.dp.toPx(), center = marker)
        drawCircle(selectedColor, radius = 8.dp.toPx(), center = marker)
        drawCircle(Color.White.copy(alpha = 0.8f), radius = 2.dp.toPx(), center = marker)
    }
}
