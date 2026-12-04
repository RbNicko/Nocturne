package com.nocturne.player.data

import org.snakeyaml.engine.v2.api.Load
import org.snakeyaml.engine.v2.api.LoadSettings

data class LyricsFileMetadata(
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long?
)

data class LyricsFileDocument(
    val metadata: LyricsFileMetadata,
    val lyrics: Lyrics
)

object LyricsFileParser {

    private const val MAX_DOCUMENT_SIZE = 1_000_000
    private const val MAX_LINES = 10_000
    private const val MAX_WORDS = 100_000

    fun parse(yaml: String): LyricsFileDocument? {
        return runCatching {
            require(yaml.isNotBlank())
            require(yaml.length <= MAX_DOCUMENT_SIZE)

            val settings = LoadSettings.builder()
                .setLabel("Nocturne Lyricsfile")
                .setAllowDuplicateKeys(false)
                .setMaxAliasesForCollections(0)
                .setCodePointLimit(MAX_DOCUMENT_SIZE)
                .build()

            val root = Load(settings)
                .loadFromString(yaml) as? Map<*, *>
                ?: error("La raíz del documento debe ser un mapa")

            val version = root["version"] as? String
            require(version == "1.0") {
                "Versión Lyricsfile no compatible"
            }

            val metadataMap = root["metadata"] as? Map<*, *>
                ?: error("Faltan los metadatos")

            val title = metadataMap["title"] as? String
            val artist = metadataMap["artist"] as? String

            require(!title.isNullOrBlank())
            require(!artist.isNullOrBlank())

            val album = metadataMap["album"] as? String

            val durationMs = metadataMap["duration_ms"]?.let {
                it.toLongValue().also { value ->
                    require(value >= 0)
                }
            }

            val metadata = LyricsFileMetadata(
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs
            )

            val instrumental =
                metadataMap["instrumental"] as? Boolean ?: false

            val plain = root["plain"] as? String

            val rawLines = root["lines"] as? List<*>
                ?: emptyList<Any>()

            require(rawLines.size <= MAX_LINES)

            var totalWords = 0

            val lines = rawLines.map { rawLine ->
                val lineMap = rawLine as? Map<*, *>
                    ?: error("Línea inválida")

                val text = lineMap["text"] as? String
                    ?: error("Una línea no tiene texto")

                val startMs = lineMap["start_ms"].toLongValue()
                require(startMs >= 0)

                val endMs = lineMap["end_ms"]?.let {
                    it.toLongValue().also { end ->
                        require(end >= startMs)
                    }
                }

                val rawWords = lineMap["words"] as? List<*>
                    ?: emptyList<Any>()

                totalWords += rawWords.size
                require(totalWords <= MAX_WORDS)

                val segments = rawWords.map { rawWord ->
                    val wordMap = rawWord as? Map<*, *>
                        ?: error("Palabra inválida")

                    val wordText = wordMap["text"] as? String
                        ?: error("Una palabra no tiene texto")

                    val wordStartMs =
                        wordMap["start_ms"].toLongValue()

                    require(wordStartMs >= 0)

                    val wordEndMs = wordMap["end_ms"]?.let {
                        it.toLongValue().also { end ->
                            require(end >= wordStartMs)
                        }
                    }

                    LyricSegment(
                        startMs = wordStartMs,
                        endMs = wordEndMs,
                        text = wordText,
                        voiceId = null,
                        type = LyricSegmentType.WORD
                    )
                }.sortedBy { it.startMs }

                LyricLine(
                    timeMs = startMs,
                    text = text,
                    endTimeMs = endMs,
                    voiceId = null,
                    segments = segments
                )
            }.sortedBy { it.timeMs }

            if (instrumental) {
                require(lines.isEmpty() && plain.isNullOrBlank()) {
                    "Una pista instrumental no debe contener letras"
                }
            }

            require(
                instrumental ||
                    lines.isNotEmpty() ||
                    !plain.isNullOrBlank()
            ) {
                "El documento no contiene letras"
            }

            val resolvedPlain = when {
                instrumental -> "♪ Instrumental ♪"
                !plain.isNullOrBlank() -> plain
                lines.isNotEmpty() -> lines.joinToString("\n") {
                    it.text
                }
                else -> null
            }

            val hasWordSync = lines.any {
                it.segments.isNotEmpty()
            }

            val syncLevel = when {
                hasWordSync -> LyricsSyncLevel.WORD
                lines.isNotEmpty() -> LyricsSyncLevel.LINE
                else -> LyricsSyncLevel.NONE
            }

            val lyrics = Lyrics(
                synced = lines,
                plain = resolvedPlain,
                source = "LRCLIB",
                syncLevel = syncLevel,
                sourceFormat = LyricsSourceFormat.LYRICSFILE
            )

            LyricsFileDocument(
                metadata = metadata,
                lyrics = lyrics
            )
        }.getOrNull()
    }

    private fun Any?.toLongValue(): Long {
        val number = this as? Number
            ?: error("Se esperaba un número entero")

        require(
            number !is Float && number !is Double
        ) {
            "Se esperaba un número entero"
        }

        return number.toString().toLongOrNull()
            ?: error("Número fuera de rango")
    }
}