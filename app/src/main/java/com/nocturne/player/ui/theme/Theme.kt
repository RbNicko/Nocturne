package com.nocturne.player.ui.theme

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nocturne.player.R

/**
 * Skin layer for Nocturne.
 *
 * DEFAULT keeps the original look untouched. New skins only add tokens
 * (colors, shapes, icons, typography, motion and player widgets) without
 * replacing the base theme.
 */
enum class AppSkin(val storageValue: String) {
    DEFAULT("DEFAULT"),
    PIXEL("PIXEL");

    companion object {
        fun fromStorage(value: String?): AppSkin =
            entries.firstOrNull { it.storageValue == value } ?: DEFAULT
    }
}

var CurrentAppSkin by mutableStateOf(AppSkin.DEFAULT)
    private set

fun updateAppSkin(skin: AppSkin) {
    CurrentAppSkin = skin
}

val isPixelSkin: Boolean
    get() = CurrentAppSkin == AppSkin.PIXEL

val PixelFontFamily = FontFamily(
    Font(R.font.pixel_regular, FontWeight.Normal),
    Font(R.font.pixel_bold, FontWeight.Bold)
)

internal val PixelBackground = Color(0xFF0A0A16)
internal val PixelSurface = Color(0xFF151528)
internal val PixelTextPrimary = Color(0xFFEAF2FF)
internal val PixelTextSecondary = Color(0xFF8B93B8)

private val PixelShape = GenericShape { size, _ ->
    val corner = minOf(minOf(size.width, size.height) * 0.12f, 28f)
    moveTo(corner, 0f)
    lineTo(size.width - corner, 0f)
    lineTo(size.width, corner)
    lineTo(size.width, size.height - corner)
    lineTo(size.width - corner, size.height)
    lineTo(corner, size.height)
    lineTo(0f, size.height - corner)
    lineTo(0f, corner)
    close()
}

fun skinShape(radius: Dp): Shape =
    if (isPixelSkin) PixelShape else RoundedCornerShape(radius)

fun skinTopShape(radius: Dp): Shape =
    if (isPixelSkin) PixelShape else RoundedCornerShape(topStart = radius, topEnd = radius)

fun skinCircleShape(): Shape =
    if (isPixelSkin) PixelShape else CircleShape

val skinBorderWidth: Dp
    get() = if (isPixelSkin) 2.dp else 1.dp

val skinPanelBorder: Color
    get() = if (isPixelSkin) Accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f)

val skinSoftFill: Color
    get() = if (isPixelSkin) PixelSurface.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.06f)

val skinSoftBorder: Color
    get() = if (isPixelSkin) Accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f)

val skinGlassFill: Color
    get() = if (isPixelSkin) PixelSurface.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.10f)

val skinDarkGlassFill: Color
    get() = if (isPixelSkin) Color(0xFF0E0E1C).copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.28f)

fun Modifier.skinPanel(
    shape: Shape,
    borderColor: Color = skinPanelBorder
): Modifier = if (isPixelSkin) {
    border(skinBorderWidth, borderColor, shape)
} else {
    this
}
