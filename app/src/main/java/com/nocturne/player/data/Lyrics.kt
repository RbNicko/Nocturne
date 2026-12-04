package com.nocturne.player.data

enum class LyricsSyncLevel {
    NONE,
    LINE,
    WORD,
    SYLLABLE
}

enum class LyricsSourceFormat {
    UNKNOWN,
    PLAIN,
    LRC,
    LYRICSFILE
}

enum class LyricSegmentType {
    WORD,
    SYLLABLE
}

data class LyricVoice(
    val id: String,
    val name: String? = null,
    val role: String? = null
)

data class LyricSegment(
    val startMs: Long,
    val endMs: Long?,
    val text: String,
    val voiceId: String? = null,
    val type: LyricSegmentType
)

data class LyricLine(
    val timeMs: Long,
    val text: String,
    val endTimeMs: Long? = null,
    val voiceId: String? = null,
    val segments: List<LyricSegment> = emptyList()
)

data class Lyrics(
    val synced: List<LyricLine>,
    val plain: String?,
    val source: String,
    val syncLevel: LyricsSyncLevel =
        when {
            synced.any { line ->
                line.segments.any {
                    it.type == LyricSegmentType.SYLLABLE
                }
            } -> LyricsSyncLevel.SYLLABLE

            synced.any { line ->
                line.segments.any {
                    it.type == LyricSegmentType.WORD
                }
            } -> LyricsSyncLevel.WORD

            synced.isEmpty() -> LyricsSyncLevel.NONE

            else -> LyricsSyncLevel.LINE
        },
    val voices: List<LyricVoice> = emptyList(),
    val sourceFormat: LyricsSourceFormat = LyricsSourceFormat.UNKNOWN
) {
    val isSynced: Boolean
        get() = syncLevel != LyricsSyncLevel.NONE && synced.isNotEmpty()

    val hasWordSync: Boolean
        get() = synced.any { line ->
            line.segments.any {
                it.type == LyricSegmentType.WORD
            }
        }

    val hasSyllableSync: Boolean
        get() = synced.any { line ->
            line.segments.any {
                it.type == LyricSegmentType.SYLLABLE
            }
        }

    val hasVoices: Boolean
        get() = voices.isNotEmpty() ||
            synced.any { line ->
                line.voiceId != null ||
                    line.segments.any { it.voiceId != null }
            }
}

sealed interface LyricsUiState {
    data object Idle : LyricsUiState
    data object Loading : LyricsUiState
    data class Found(val lyrics: Lyrics) : LyricsUiState
    data class NotFound(val onlineDisabled: Boolean) : LyricsUiState
}


object LrcParser {


private val timestamp = Regex(
    """\[(\d{1,3}):([0-5]\d)(?:[.:](\d{1,3}))?]"""
)

private val inlineTimestamp = Regex(
    """<(\d{1,3}):([0-5]\d)(?:[.:](\d{1,3}))?>"""
)

private val backgroundLine = Regex(
    """^\[\s*(?:bg|bv|bcv|background)\s*:(.*)]\s*$""",
    RegexOption.IGNORE_CASE
)

private val voiceTag = Regex(
    """^(?:<\s*(v\d+|bv|bcv|lead|background|bg)\s*>|(v\d+|bv|bcv|lead|background|bg)\s*:)\s*""",
    RegexOption.IGNORE_CASE
)

    private fun parseMs(
        minutes: String,
        seconds: String,
        fraction: String?
    ): Long {
        val millis = when (fraction?.length) {
            null, 0 -> 0L
            1 -> fraction.toLong() * 100
            2 -> fraction.toLong() * 10
            else -> fraction.take(3).toLong()
        }

        return minutes.toLong() * 60_000 +
            seconds.toLong() * 1_000 +
            millis
    }

    private fun extractVoiceId(
        content: String
    ): Pair<String?, String> {
        val match = voiceTag.find(content)
            ?: return null to content

        val rawVoice = match.groupValues
            .drop(1)
            .firstOrNull { it.isNotBlank() }
            ?: return null to content

        val voiceId = when (rawVoice.lowercase()) {
            "lead" -> "v1"
            "background", "bg", "bv" -> "bcv"
            else -> rawVoice.lowercase()
        }

        return voiceId to content
            .removeRange(match.range)
            .trim()
    }

    private fun parseWordSegments(
        content: String,
        voiceId: String?
    ): List<LyricSegment> {
        val matches = inlineTimestamp.findAll(content).toList()

        if (matches.isEmpty()) return emptyList()

        val segments = matches.mapIndexedNotNull { index, match ->
            val nextMatch = matches.getOrNull(index + 1)

            val chunkStart = match.range.last + 1
            val chunkEnd = nextMatch?.range?.first ?: content.length

            val wordText = content
                .substring(chunkStart, chunkEnd)

            if (wordText.isBlank()) {
                return@mapIndexedNotNull null
            }

            val startMs = parseMs(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3]
            )

            LyricSegment(
                startMs = startMs,
                endMs = null,
                text = wordText,
                voiceId = voiceId,
                type = LyricSegmentType.WORD
            )
        }

        return segments.mapIndexed { index, segment ->
            segment.copy(
                endMs = segments.getOrNull(index + 1)?.startMs
            )
        }
    }

fun parse(text: String): List<LyricLine> {
    val lines = mutableListOf<LyricLine>()

fun timestampMs(match: MatchResult): Long =
    parseMs(
        match.groupValues[1],
        match.groupValues[2],
        match.groupValues[3]
    )

    for (raw in text.lines()) {

        // 1. Registros independientes de voz secundaria: [bg:...]
        val backgroundMatch = backgroundLine.matchEntire(raw)

        if (backgroundMatch != null) {
            val content = backgroundMatch.groupValues[1].trim()
            val inlineMatches = inlineTimestamp.findAll(content).toList()

            if (inlineMatches.isEmpty()) continue

            val segments = parseWordSegments(content, "bcv")
            val endTimeMs = timestampMs(inlineMatches.last())

            val finalSegments = segments.mapIndexed { index, segment ->
                if (index == segments.lastIndex) {
                    segment.copy(endMs = endTimeMs)
                } else {
                    segment
                }
            }

            val lyricText = finalSegments
                .joinToString("") { it.text }
                .trim()

            lines.add(
                LyricLine(
                    timeMs = timestampMs(inlineMatches.first()),
                    text = lyricText.ifEmpty { "♪" },
                    endTimeMs = endTimeMs,
                    voiceId = "bcv",
                    segments = finalSegments
                )
            )

            continue
        }

        // 2. Líneas LRC convencionales.
        val matches = timestamp.findAll(raw).toList()

        if (matches.isEmpty()) continue

        val rawContent = raw
            .replace(timestamp, "")
            .trim()

        val (voiceId, content) = extractVoiceId(rawContent)
        val segments = parseWordSegments(content, voiceId)

        val inlineMatches = inlineTimestamp.findAll(content).toList()

        val endTimeMs = inlineMatches.lastOrNull()?.let {
            timestampMs(it)
        }

        val finalSegments = segments.mapIndexed { index, segment ->
            if (index == segments.lastIndex && endTimeMs != null) {
                segment.copy(endMs = endTimeMs)
            } else {
                segment
            }
        }

        val lyricText = if (finalSegments.isNotEmpty()) {
            finalSegments.joinToString("") { it.text }.trim()
        } else {
            content.replace(inlineTimestamp, "").trim()
        }

        for (match in matches) {
            lines.add(
                LyricLine(
                    timeMs = timestampMs(match),
                    text = lyricText.ifEmpty { "♪" },
                    endTimeMs = endTimeMs,
                    voiceId = voiceId,
                    segments = finalSegments
                )
            )
        }
    }

    return lines.sortedBy { it.timeMs }
}

    fun looksSynced(text: String): Boolean =
        parse(text).size >= 2

    fun stripTimestamps(text: String): String =
        text.lines()
            .map { line ->
                val backgroundMatch = backgroundLine.matchEntire(line.trim())

                if (backgroundMatch != null) {
                    backgroundMatch.groupValues[1]
                        .replace(inlineTimestamp, "")
                        .trim()
                } else {
                    val withoutTimestamps = line
                        .replace(timestamp, "")
                        .replace(inlineTimestamp, "")
                        .trim()

                    extractVoiceId(withoutTimestamps).second
                }
            }
            .joinToString("\n")
            .trim()
}
