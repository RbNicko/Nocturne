package com.nocturne.player.data

import android.content.Context
import com.nocturne.player.R

data class AlbumInfo(
    val title: String,
    val artist: String,
    val trackCount: Int,
    val year: Int?,
    val tracks: List<AudioTrack>
) {
    val genre: String?
        get() {
            val genres = tracks.mapNotNull {
                it.genre?.trim()?.takeIf(String::isNotBlank)
            }
            val ranked = genres
                .groupingBy { it.lowercase() }
                .eachCount()
                .entries
                .sortedByDescending { it.value }

            val first = ranked.firstOrNull() ?: return null
            val firstLabel = genres.first { it.equals(first.key, ignoreCase = true) }
            val second = ranked.getOrNull(1) ?: return firstLabel
            val third = ranked.getOrNull(2)

            if (third != null && second.value <= third.value) {
                return firstLabel
            }

            val secondLabel = genres.first { it.equals(second.key, ignoreCase = true) }
            return "$firstLabel · $secondLabel"
        }

    fun audioFormat(context: Context): String {
        val formats = tracks
            .mapNotNull { it.audioFormat?.takeIf(String::isNotBlank) }
            .distinct()

        return when {
            formats.isEmpty() -> context.getString(R.string.info_unavailable)
            formats.size == 1 -> formats.first()
            else -> context.getString(R.string.info_various_formats)
        }
    }

    fun audioQuality(context: Context): String {
        val qualities = tracks
            .mapNotNull { it.audioQuality?.takeIf(String::isNotBlank) }
            .distinct()

        return when {
            qualities.isEmpty() -> context.getString(R.string.info_unavailable)
            qualities.size > 1 -> context.getString(R.string.info_mixed)
            tracks.any { it.audioQuality.isNullOrBlank() } ->
                context.getString(R.string.info_partial)
            else -> qualities.first()
        }
    }
}
