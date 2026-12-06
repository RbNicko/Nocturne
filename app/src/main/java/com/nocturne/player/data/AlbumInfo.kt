package com.nocturne.player.data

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

            // Include the runner-up only when it has a clear lead over third place.
            if (third != null && second.value <= third.value) {
                return firstLabel
            }

            val secondLabel = genres.first { it.equals(second.key, ignoreCase = true) }
            return "$firstLabel · $secondLabel"
        }

    val audioFormat: String
        get() {
            val formats = tracks
                .mapNotNull { it.audioFormat?.takeIf(String::isNotBlank) }
                .distinct()

            return when {
                formats.isEmpty() -> "No disponible"
                formats.size == 1 -> formats.first()
                else -> "Varios formatos"
            }
        }

    val audioQuality: String
        get() {
            val qualities = tracks
                .mapNotNull { it.audioQuality?.takeIf(String::isNotBlank) }
                .distinct()

            return when {
                qualities.isEmpty() -> "No disponible"
                qualities.size > 1 -> "Mixta"
                tracks.any { it.audioQuality.isNullOrBlank() } -> "Parcial"
                else -> qualities.first()
            }
        }
}
