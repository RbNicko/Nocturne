package com.nocturne.player

import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import com.nocturne.player.data.ArtworkLoader
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.ui.theme.AppSkin
import com.nocturne.player.ui.theme.updateAccentColor
import com.nocturne.player.ui.theme.updateAppSkin
import com.nocturne.player.ui.theme.updateSecondaryAccentColor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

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

fun NocturneViewModel.updateMiniPlayerPosition(position: String) {
    settingsStore.setMiniPlayerPosition(position)
    miniPlayerPosition = position
}

fun NocturneViewModel.updateLyricsAnimationSettings(settings: LyricsAnimationSettings) {
    settingsStore.updateLyricsAnimationSettings(settings)
    lyricsAnimationSettings = settings
}

fun NocturneViewModel.updateAppSkinPreference(skin: AppSkin) {
    settingsStore.setAppSkin(skin.storageValue)
    appSkin = skin
    updateAppSkin(skin)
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

fun NocturneViewModel.updateCoverPalettePreference(enabled: Boolean) {
    settingsStore.updateCoverPaletteEnabled(enabled)
    useCoverPalette = enabled
    applyCoverPalette(playbackState.value.artworkUri)
}

internal fun NocturneViewModel.applyCoverPalette(artworkUri: Uri?) {
    coverPaletteJob?.cancel()
    coverPaletteJob = null

    if (!useCoverPalette || artworkUri == null) {
        updateAccentColor(Color(accentColorArgb))
        updateSecondaryAccentColor(Color(secondaryAccentColorArgb))
        return
    }

    coverPaletteJob = viewModelScope.launch {
        val colors = try {
            ArtworkLoader.paletteColors(getApplication(), artworkUri)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            emptyList()
        }

        val storedPrimary = Color(accentColorArgb)
        val primary = colors.firstOrNull() ?: storedPrimary
        val secondary = colors.drop(1).firstOrNull { it != primary }
            ?: if (colors.isEmpty()) Color(secondaryAccentColorArgb) else primary

        updateAccentColor(primary)
        updateSecondaryAccentColor(secondary)
        coverPaletteJob = null
    }
}
