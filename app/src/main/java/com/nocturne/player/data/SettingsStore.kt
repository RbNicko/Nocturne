package com.nocturne.player.data

import android.content.Context
import com.nocturne.player.lyrics.animation.LyricsAnimationSettings
import com.nocturne.player.lyrics.animation.LyricsAnimationStyle

data class LastPlaybackState(
    val trackId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val savedAt: Long
)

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

    fun getMiniPlayerPosition(): String =
        prefs.getString(KEY_MINI_PLAYER_POSITION, "DEFAULT") ?: "DEFAULT"

    fun setMiniPlayerPosition(position: String) {
        prefs.edit().putString(KEY_MINI_PLAYER_POSITION, position).apply()
    }

    fun hasFreeCapsulePosition(): Boolean =
        prefs.contains(KEY_FREE_CAPSULE_X)

    fun getFreeCapsuleX(): Float =
        prefs.getFloat(KEY_FREE_CAPSULE_X, 0f)

    fun getFreeCapsuleY(): Float =
        prefs.getFloat(KEY_FREE_CAPSULE_Y, 0f)

    fun getFreeCapsuleSide(): String =
        prefs.getString(KEY_FREE_CAPSULE_SIDE, "LEFT") ?: "LEFT"

    fun saveFreeCapsulePosition(xFraction: Float, yFraction: Float, side: String) {
        prefs.edit()
            .putFloat(KEY_FREE_CAPSULE_X, xFraction)
            .putFloat(KEY_FREE_CAPSULE_Y, yFraction)
            .putString(KEY_FREE_CAPSULE_SIDE, side)
            .apply()
    }

    fun getAppSkin(): String =
        prefs.getString(KEY_APP_SKIN, APP_SKIN_DEFAULT) ?: APP_SKIN_DEFAULT

    fun setAppSkin(skin: String) {
        prefs.edit().putString(KEY_APP_SKIN, skin).apply()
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

    fun isCoverPaletteEnabled(): Boolean =
        prefs.getBoolean(KEY_USE_COVER_PALETTE, false)

    fun updateCoverPaletteEnabled(enabled: Boolean) {
        prefs.edit()
            .putBoolean(KEY_USE_COVER_PALETTE, enabled)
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

    fun getLastPlayback(): LastPlaybackState? {
        val trackId = prefs.getLong(KEY_LAST_TRACK_ID, -1L)

        if (trackId <= 0L) return null

        return LastPlaybackState(
            trackId = trackId,
            positionMs = prefs.getLong(KEY_LAST_POSITION_MS, 0L),
            durationMs = prefs.getLong(KEY_LAST_DURATION_MS, 0L),
            savedAt = prefs.getLong(KEY_LAST_SAVED_AT, 0L)
        )
    }

    fun saveLastPlayback(
        trackId: Long,
        positionMs: Long,
        durationMs: Long
    ) {
        prefs.edit()
            .putLong(KEY_LAST_TRACK_ID, trackId)
            .putLong(KEY_LAST_POSITION_MS, positionMs.coerceAtLeast(0L))
            .putLong(KEY_LAST_DURATION_MS, durationMs.coerceAtLeast(0L))
            .putLong(KEY_LAST_SAVED_AT, System.currentTimeMillis())
            .apply()
    }

    fun clearLastPlayback() {
        prefs.edit()
            .remove(KEY_LAST_TRACK_ID)
            .remove(KEY_LAST_POSITION_MS)
            .remove(KEY_LAST_DURATION_MS)
            .remove(KEY_LAST_SAVED_AT)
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
        const val KEY_APP_SKIN = "app_skin"
        const val APP_SKIN_DEFAULT = "DEFAULT"
        const val KEY_ACCENT_COLOR = "accent_color"
        const val KEY_SECONDARY_ACCENT_COLOR = "secondary_accent_color"
        const val KEY_USE_COVER_PALETTE = "use_cover_palette"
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
        const val KEY_MINI_PLAYER_POSITION = "mini_player_position"
        const val KEY_FREE_CAPSULE_X = "free_capsule_x"
        const val KEY_FREE_CAPSULE_Y = "free_capsule_y"
        const val KEY_FREE_CAPSULE_SIDE = "free_capsule_side"
        const val KEY_LAST_TRACK_ID = "last_track_id"
        const val KEY_LAST_POSITION_MS = "last_position_ms"
        const val KEY_LAST_DURATION_MS = "last_duration_ms"
        const val KEY_LAST_SAVED_AT = "last_saved_at"
    }
}