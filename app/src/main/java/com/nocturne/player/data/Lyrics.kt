package com.nocturne.player.data

/** Una línea de letra con el momento (ms) en que empieza. */
data class LyricLine(
    val timeMs: Long,
    val text: String
)

/**
 * Letra de una canción.
 * [synced] trae las líneas con su tiempo (vacía si la letra no está sincronizada);
 * [plain] es la letra completa en texto.
 */
data class Lyrics(
    val synced: List<LyricLine>,
    val plain: String?,
    val source: String
) {
    val isSynced: Boolean
        get() = synced.isNotEmpty()
}

/** Lo que muestra la hoja de letras. */
sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Found(val lyrics: Lyrics) : LyricsUiState
    data class NotFound(val onlineDisabled: Boolean) : LyricsUiState
}

/** Lee letras en formato LRC: "[01:23.45] texto". */
object LrcParser {

    private val timestamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(text: String): List<LyricLine> {
        val lines = ArrayList<LyricLine>()

        for (raw in text.lines()) {
            val matches = timestamp.findAll(raw).toList()

            // Las líneas sin tiempo (etiquetas como [ar:...]) se ignoran.
            if (matches.isEmpty()) continue

            val content = raw.replace(timestamp, "").trim()

            for (match in matches) {
                val minutes = match.groupValues[1].toLong()
                val seconds = match.groupValues[2].toLong()
                val fraction = match.groupValues[3]

                val millis = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100
                    2 -> fraction.toLong() * 10
                    else -> fraction.take(3).toLong()
                }

                lines.add(
                    LyricLine(
                        timeMs = minutes * 60_000 + seconds * 1_000 + millis,
                        text = content
                    )
                )
            }
        }

        return lines.sortedBy { it.timeMs }
    }

    fun looksSynced(text: String): Boolean = parse(text).size >= 2

    fun stripTimestamps(text: String): String =
        text.lines().joinToString("\n") { it.replace(timestamp, "").trim() }
}