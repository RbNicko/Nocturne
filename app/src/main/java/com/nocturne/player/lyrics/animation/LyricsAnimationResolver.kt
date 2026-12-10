package com.nocturne.player.lyrics.animation

object LyricsAnimationResolver {

    fun resolve(
        settings: LyricsAnimationSettings,
        mode: LyricsAnimationMode
    ): LyricsAnimationProfile {

        val effectsEnabled =
            settings.animationsEnabled && !settings.reduceMotion

        if (!effectsEnabled) {
            return LyricsAnimationProfile(
                mode = mode,
                transition = LyricsAnimationStyle.NONE,
                durationMs = 0,
                lineOpacityEnabled = false,
                lineBlurEnabled = false,
                lineTranslationEnabled = false,
                lineScaleEnabled = false,
                wordGlowEnabled = false
            )
        }

        val style = when (mode) {
            LyricsAnimationMode.MINI -> settings.miniStyle
            LyricsAnimationMode.COMPACT -> settings.compactStyle
            LyricsAnimationMode.FULLSCREEN -> settings.fullscreenStyle
        }

        val resolvedStyle = if (
            style in listOf(
                LyricsAnimationStyle.FIRE,
                LyricsAnimationStyle.SHATTER,
                LyricsAnimationStyle.LIQUID,
                LyricsAnimationStyle.PARTICLES
            ) && !settings.specialEffectsEnabled
        ) {
            LyricsAnimationStyle.FADE
        } else {
            style
        }

        return LyricsAnimationProfile(
            mode = mode,
            transition = resolvedStyle,
            durationMs = when (mode) {
                LyricsAnimationMode.MINI -> 140
                LyricsAnimationMode.COMPACT -> 260
                LyricsAnimationMode.FULLSCREEN -> 450
            },
            lineOpacityEnabled = settings.lineOpacityEnabled,
            lineBlurEnabled = settings.lineBlurEnabled,
            lineTranslationEnabled = settings.lineTranslationEnabled,
            lineScaleEnabled = settings.lineScaleEnabled,
            wordGlowEnabled = settings.wordGlowEnabled
        )
    }
}