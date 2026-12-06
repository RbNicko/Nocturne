package com.nocturne.player.data

import android.content.Context

/**
 * Guarda los ajustes del usuario en el teléfono.
 * Por ahora: las carpetas excluidas de la biblioteca.
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "nocturne_settings",
        Context.MODE_PRIVATE
    )

    /**
     * Rutas relativas de las carpetas excluidas, con "/" al final.
     * Ejemplo: "Music/Podcasts/"
     */
    fun getExcludedFolders(): Set<String> =
        prefs.getStringSet(KEY_EXCLUDED_FOLDERS, emptySet())
            ?.toSet()
            ?: emptySet()

    fun setExcludedFolders(folders: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_EXCLUDED_FOLDERS, folders)
            .apply()
    }

    /** Si se permite buscar letras en internet (por defecto, sí). */
    fun isOnlineLyricsEnabled(): Boolean =
        prefs.getBoolean(KEY_ONLINE_LYRICS, true)

    fun updateOnlineLyricsEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_ONLINE_LYRICS, enabled)
            .apply()
    }

    fun isMiniLyricsPreviewEnabled(): Boolean =
        prefs.getBoolean(KEY_MINI_LYRICS_PREVIEW, true)

    fun updateMiniLyricsPreviewEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_MINI_LYRICS_PREVIEW, enabled)
            .apply()
    }

    fun getAccentColorArgb(): Int =
        prefs.getInt(KEY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR)

    fun setAccentColorArgb(color: Int) {
        prefs.edit()
            .putInt(KEY_ACCENT_COLOR, color)
            .apply()
    }

    fun getSecondaryAccentColorArgb(): Int =
        prefs.getInt(KEY_SECONDARY_ACCENT_COLOR, DEFAULT_ACCENT_COLOR)

    fun setSecondaryAccentColorArgb(color: Int) {
        prefs.edit()
            .putInt(KEY_SECONDARY_ACCENT_COLOR, color)
            .apply()
    }

    private companion object {
        const val KEY_EXCLUDED_FOLDERS = "excluded_folders"
        const val KEY_ONLINE_LYRICS = "online_lyrics"
        const val KEY_MINI_LYRICS_PREVIEW = "mini_lyrics_preview"
        const val KEY_ACCENT_COLOR = "accent_color"
        const val KEY_SECONDARY_ACCENT_COLOR = "secondary_accent_color"
        const val DEFAULT_ACCENT_COLOR = -4_809_473 // #FFB69CFF
    }
}
