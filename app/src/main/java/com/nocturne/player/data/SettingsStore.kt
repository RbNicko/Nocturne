package com.nocturne.player.data

import android.content.Context
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationStyle


class SettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "nocturne_settings",
        Context.MODE_PRIVATE
    )

    fun getExcludedFolders(): Set<String> =
        prefs.getStringSet(KEY_EXCLUDED_FOLDERS, emptySet())
            ?.toSet()
            ?: emptySet()

    fun setExcludedFolders(folders: Set<String>) {
        prefs.edit()
            .putStringSet(KEY_EXCLUDED_FOLDERS, folders)
            .apply()
    }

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

    fun getMiniPlayerEffect(): String =
    prefs.getString(KEY_MINI_PLAYER_EFFECT, "NONE") ?: "NONE"

    fun setMiniPlayerEffect(effect: String) {
        prefs.edit().putString(KEY_MINI_PLAYER_EFFECT, effect).apply()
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


    fun getLyricsAnimationSettings(): LyricsAnimationSettings {
        return LyricsAnimationSettings(
            animationsEnabled = prefs.getBoolean(KEY_LYRICS_ANIMATIONS, true),
            reduceMotion = prefs.getBoolean(KEY_REDUCE_LYRICS_MOTION, false),
            specialEffectsEnabled = prefs.getBoolean(KEY_SPECIAL_LYRICS_EFFECTS, false),

            lineOpacityEnabled = prefs.getBoolean(KEY_LINE_OPACITY, true),
            lineBlurEnabled = prefs.getBoolean(KEY_LINE_BLUR, true),
            lineTranslationEnabled = prefs.getBoolean(KEY_LINE_TRANSLATION, true),
            lineScaleEnabled = prefs.getBoolean(KEY_LINE_SCALE, true),
            wordGlowEnabled = prefs.getBoolean(KEY_WORD_GLOW, true),

            miniStyle = getAnimationStyle(
                KEY_MINI_LYRICS_STYLE,
                LyricsAnimationStyle.FADE
            ),
            compactStyle = getAnimationStyle(
                KEY_COMPACT_LYRICS_STYLE,
                LyricsAnimationStyle.FADE_SLIDE
            ),
            fullscreenStyle = getAnimationStyle(
                KEY_FULLSCREEN_LYRICS_STYLE,
                LyricsAnimationStyle.BLUR
            )
        )
    }

    fun updateLyricsAnimationSettings(settings: LyricsAnimationSettings) {
        prefs.edit()
            .putBoolean(KEY_LYRICS_ANIMATIONS, settings.animationsEnabled)
            .putBoolean(KEY_REDUCE_LYRICS_MOTION, settings.reduceMotion)
            .putBoolean(KEY_SPECIAL_LYRICS_EFFECTS, settings.specialEffectsEnabled)
            .putString(KEY_MINI_LYRICS_STYLE, settings.miniStyle.name)
            .putString(KEY_COMPACT_LYRICS_STYLE, settings.compactStyle.name)
            .putString(KEY_FULLSCREEN_LYRICS_STYLE, settings.fullscreenStyle.name)
            .putBoolean(KEY_LINE_OPACITY, settings.lineOpacityEnabled)
            .putBoolean(KEY_LINE_BLUR, settings.lineBlurEnabled)
            .putBoolean(KEY_LINE_TRANSLATION, settings.lineTranslationEnabled)
            .putBoolean(KEY_LINE_SCALE, settings.lineScaleEnabled)
            .putBoolean(KEY_WORD_GLOW, settings.wordGlowEnabled)
            .apply()
    }

    private fun getAnimationStyle(
        key: String,
        default: LyricsAnimationStyle
    ): LyricsAnimationStyle {
        val savedStyle = prefs.getString(key, null)

        return runCatching {
            savedStyle?.let { LyricsAnimationStyle.valueOf(it) }
        }.getOrNull() ?: default
    }

    private companion object {
        const val KEY_EXCLUDED_FOLDERS = "excluded_folders"
        const val KEY_ONLINE_LYRICS = "online_lyrics"
        const val KEY_MINI_LYRICS_PREVIEW = "mini_lyrics_preview"
        const val KEY_ACCENT_COLOR = "accent_color"
        const val KEY_SECONDARY_ACCENT_COLOR = "secondary_accent_color"
        const val DEFAULT_ACCENT_COLOR = -4_809_473
        const val KEY_LYRICS_ANIMATIONS = "lyrics_animations"
        const val KEY_REDUCE_LYRICS_MOTION = "reduce_lyrics_motion"
        const val KEY_SPECIAL_LYRICS_EFFECTS = "special_lyrics_effects"

        const val KEY_MINI_LYRICS_STYLE = "mini_lyrics_style"
        const val KEY_COMPACT_LYRICS_STYLE = "compact_lyrics_style"
        const val KEY_FULLSCREEN_LYRICS_STYLE = "fullscreen_lyrics_style"

        const val KEY_LINE_OPACITY = "lyrics_line_opacity"
        const val KEY_LINE_BLUR = "lyrics_line_blur"
        const val KEY_LINE_TRANSLATION = "lyrics_line_translation"
        const val KEY_LINE_SCALE = "lyrics_line_scale"
        const val KEY_WORD_GLOW = "lyrics_word_glow"
        const val KEY_MINI_PLAYER_EFFECT = "mini_player_effect"
    }
}