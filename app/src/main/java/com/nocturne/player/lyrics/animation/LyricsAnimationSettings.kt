package com.nocturne.player.lyrics.animation

data class LyricsAnimationSettings(
    val animationsEnabled: Boolean = true,
    val reduceMotion: Boolean = false,
    val specialEffectsEnabled: Boolean = false,

    val miniStyle: LyricsAnimationStyle = LyricsAnimationStyle.FADE,
    val compactStyle: LyricsAnimationStyle = LyricsAnimationStyle.FADE_SLIDE,
    val fullscreenStyle: LyricsAnimationStyle = LyricsAnimationStyle.BLUR,

    val lineOpacityEnabled: Boolean = true,
    val lineBlurEnabled: Boolean = true,
    val lineTranslationEnabled: Boolean = true,
    val lineScaleEnabled: Boolean = true,
    val wordGlowEnabled: Boolean = true
) {
    companion object {
        val Default = LyricsAnimationSettings()
    }
}