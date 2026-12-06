package com.nocturne.player.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

val Background = Color(0xFF000000)
val SurfaceDark = Color(0xFF111111)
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
val TextPrimary = Color(0xFFF5F3FA)
val TextSecondary = Color(0xFF929099)
