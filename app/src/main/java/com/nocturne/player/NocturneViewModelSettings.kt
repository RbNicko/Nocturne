package com.nocturne.player

import androidx.compose.ui.graphics.Color
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.ui.theme.updateAccentColor
import com.nocturne.player.ui.theme.updateSecondaryAccentColor

fun NocturneViewModel.updateOnlineLyricsEnabled(enabled: Boolean) {
    settingsStore.updateOnlineLyricsEnabled(enabled)
    onlineLyricsEnabled = enabled

    lyricsForId = null
}

fun NocturneViewModel.updateMiniLyricsPreviewEnabled(enabled: Boolean) {
    settingsStore.updateMiniLyricsPreviewEnabled(enabled)
    miniLyricsPreviewEnabled = enabled
}

fun NocturneViewModel.updateMiniPlayerEffect(effect: String) {
    settingsStore.setMiniPlayerEffect(effect)
    miniPlayerEffect = effect
}

fun NocturneViewModel.updateLyricsAnimationSettings(settings: LyricsAnimationSettings) {
    settingsStore.updateLyricsAnimationSettings(settings)
    lyricsAnimationSettings = settings
}

fun NocturneViewModel.updateAccentColorPreference(colorArgb: Int) {
    settingsStore.setAccentColorArgb(colorArgb)
    accentColorArgb = colorArgb
    updateAccentColor(Color(colorArgb))
}

fun NocturneViewModel.updateSecondaryAccentColorPreference(colorArgb: Int) {
    settingsStore.setSecondaryAccentColorArgb(colorArgb)
    secondaryAccentColorArgb = colorArgb
    updateSecondaryAccentColor(Color(colorArgb))
}
