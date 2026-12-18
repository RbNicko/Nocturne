package com.nocturne.player.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

val Background: Color
    get() = if (isPixelSkin) PixelBackground else Color(0xFF000000)

val SurfaceDark: Color
    get() = if (isPixelSkin) PixelSurface else Color(0xFF111111)
var Accent by mutableStateOf(Color(0xFFB69CFF))
    private set

var SecondaryAccent by mutableStateOf(Color(0xFFB69CFF))
    private set

fun updateAccentColor(color: Color) {
    Accent = color
}

fun updateSecondaryAccentColor(color: Color) {
    SecondaryAccent = color
}
val TextPrimary: Color
    get() = if (isPixelSkin) PixelTextPrimary else Color(0xFFF5F3FA)

val TextSecondary: Color
    get() = if (isPixelSkin) PixelTextSecondary else Color(0xFFA6A3AE)
