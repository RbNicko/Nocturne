package com.nocturne.player.lyrics.animation

enum class LyricsAnimationMode {
    MINI,
    COMPACT,
    FULLSCREEN
}

data class LyricsAnimationProfile(
    val mode: LyricsAnimationMode,
    val transition: LyricsAnimationStyle,
    val durationMs: Int,

    val lineOpacityEnabled: Boolean,
    val lineBlurEnabled: Boolean,
    val lineTranslationEnabled: Boolean,
    val lineScaleEnabled: Boolean,
    val wordGlowEnabled: Boolean
)