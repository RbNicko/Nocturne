package com.nocturne.player.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

/**
 * Busca la letra de una canción, por este orden:
 *  1. Caché del teléfono (letras ya encontradas).
 *  2. Letra incrustada en el archivo (FLAC o MP3).
 *  3. Internet (servicio LRCLIB), solo si el usuario lo permite en Ajustes.
 */
object LyricsRepository {

    private const val NEGATIVE_CACHE_MS = 7L * 24 * 60 * 60 * 1000

    private sealed interface Online {
        data class Found(
            val lyrics: Lyrics,
            val lyricsFileMetadata: LyricsFileMetadata? = null
        ) : Online

        data object NotFound : Online
        data object Failed : Online
    }

    suspend fun load(
        context: Context,
        track: AudioTrack,
        allowOnline: Boolean
    ): Lyrics? = withContext(Dispatchers.IO) {

        val cacheFile = File(context.filesDir, "lyrics/${track.id}.json")

        // 1. Caché
        val cached = readCache(cacheFile)

        android.util.Log.d(
        "NocturneLyrics",
        "LOAD track=${track.id} cache=${cached?.javaClass?.simpleName} allowOnline=$allowOnline"
        )

        if (cached is CacheEntry.Hit) {
    cached.lyrics.synced.forEach { line ->
        android.util.Log.d(
            "NocturneLyrics",
            "CACHE LINE voice=${line.voiceId} start=${line.timeMs} end=${line.endTimeMs} text=${line.text}"
        )

        line.segments.forEach { segment ->
            android.util.Log.d(
                "NocturneLyrics",
                "CACHE SEG voice=${segment.voiceId} start=${segment.startMs} end=${segment.endMs} text=${segment.text}"
            )
        }
    }

    return@withContext cached.lyrics
}

        // 2. Letra incrustada en el archivo
        val embedded = runCatching { readEmbedded(context, track) }.getOrNull()

        if (embedded != null) {
            writeCache(cacheFile, embedded)
            return@withContext embedded
        }

        // 3. Internet
        if (!allowOnline) return@withContext null

        // Si hace poco no se encontró, no se vuelve a preguntar.
        if (cached is CacheEntry.Miss &&
            System.currentTimeMillis() - cached.savedAt < NEGATIVE_CACHE_MS
        ) {
            return@withContext null
        }

        when (val result = fetchOnline(track)) {
            is Online.Found -> {
                writeCache(cacheFile, result.lyrics)
                result.lyrics
            }

            Online.NotFound -> {
                writeMiss(cacheFile)
                null
            }

            // Un fallo de red no se guarda: se podrá reintentar.
            Online.Failed -> null
        }
    }

    // ------------------------------------------------------------------
    // CACHÉ
    // ------------------------------------------------------------------

    private sealed interface CacheEntry {
        data class Hit(val lyrics: Lyrics) : CacheEntry
        data class Miss(val savedAt: Long) : CacheEntry
    }


    private fun readCache(file: File): CacheEntry? {
        if (!file.exists()) return null

        return runCatching {
        val json = JSONObject(file.readText())

        val version = json.optInt("version", -1)
        require(version == 4) { "Versión de caché incompatible" }

        if (json.optBoolean("none", false)) {
            return@runCatching CacheEntry.Miss(file.lastModified())
        }

            val array = json.optJSONArray("synced") ?: JSONArray()

            val voices = mutableListOf<LyricVoice>()
            val voicesArray = json.optJSONArray("voices") ?: JSONArray()

            for (index in 0 until voicesArray.length()) {
                val item = voicesArray.optJSONObject(index) ?: continue

                voices.add(
                    LyricVoice(
                        id = item.optString("id"),
                        name = item.optString("name").takeIf { it.isNotBlank() },
                        role = item.optString("role").takeIf { it.isNotBlank() }
                    )
                )
            }

            val lines = (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)

                if (version == 1) {
                    LyricLine(
                        timeMs = item.getLong("t"),
                        text = item.getString("l")
                    )
                } else {
                    val segmentsArray =
                        item.optJSONArray("segments") ?: JSONArray()

                    val segments = (0 until segmentsArray.length()).mapNotNull {
                        segmentIndex ->
                        val segment = segmentsArray.optJSONObject(segmentIndex)
                            ?: return@mapNotNull null

                        val type = runCatching {
                            LyricSegmentType.valueOf(
                                segment.optString("type")
                            )
                        }.getOrNull() ?: return@mapNotNull null

                        LyricSegment(
                            startMs = segment.getLong("start"),
                            endMs = if (
                                segment.isNull("end") ||
                                !segment.has("end")
                            ) null else segment.getLong("end"),
                            text = segment.getString("text"),
                            voiceId = segment.optString("voice")
                                .takeIf { it.isNotBlank() },
                            type = type
                        )
                    }

                    LyricLine(
                        timeMs = item.getLong("t"),
                        text = item.getString("l"),
                        endTimeMs = if (
                            item.isNull("end") ||
                            !item.has("end")
                        ) null else item.getLong("end"),
                        voiceId = item.optString("voice")
                            .takeIf { it.isNotBlank() },
                        segments = segments
                    )
                }
            }

            val syncLevel = if (version == 1) {
                if (lines.isEmpty()) LyricsSyncLevel.NONE
                else LyricsSyncLevel.LINE
            } else {
                runCatching {
                    LyricsSyncLevel.valueOf(json.optString("syncLevel"))
                }.getOrDefault(
                    if (lines.isEmpty()) LyricsSyncLevel.NONE
                    else LyricsSyncLevel.LINE
                )
            }

            val sourceFormat = if (version == 1) {
                LyricsSourceFormat.UNKNOWN
            } else {
                runCatching {
                    LyricsSourceFormat.valueOf(json.optString("sourceFormat"))
                }.getOrDefault(LyricsSourceFormat.UNKNOWN)
            }

            CacheEntry.Hit(
                Lyrics(
                    synced = lines,
                    plain = if (json.isNull("plain")) null
                        else json.optString("plain"),
                    source = json.optString("source", ""),
                    syncLevel = syncLevel,
                    voices = voices,
                    sourceFormat = sourceFormat
                )
            )
        }.getOrNull()
    }

    private fun writeCache(file: File, lyrics: Lyrics) {
    runCatching {
        file.parentFile?.mkdirs()

        val voicesArray = JSONArray()

        lyrics.voices.forEach { voice ->
            voicesArray.put(
                JSONObject()
                    .put("id", voice.id)
                    .put("name", voice.name ?: JSONObject.NULL)
                    .put("role", voice.role ?: JSONObject.NULL)
            )
        }

        val linesArray = JSONArray()

        lyrics.synced.forEach { line ->
            val segmentsArray = JSONArray()

            line.segments.forEach { segment ->
                segmentsArray.put(
                    JSONObject()
                        .put("start", segment.startMs)
                        .put("end", segment.endMs ?: JSONObject.NULL)
                        .put("text", segment.text)
                        .put("voice", segment.voiceId ?: JSONObject.NULL)
                        .put("type", segment.type.name)
                )
            }

            linesArray.put(
                JSONObject()
                    .put("t", line.timeMs)
                    .put("l", line.text)
                    .put("end", line.endTimeMs ?: JSONObject.NULL)
                    .put("voice", line.voiceId ?: JSONObject.NULL)
                    .put("segments", segmentsArray)
            )
        }

        val json = JSONObject()
            .put("version", 4)
            .put("syncLevel", lyrics.syncLevel.name)
            .put("sourceFormat", lyrics.sourceFormat.name)
            .put("synced", linesArray)
            .put("plain", lyrics.plain ?: JSONObject.NULL)
            .put("source", lyrics.source)
            .put("voices", voicesArray)

        file.writeText(json.toString())
    }
}


    private fun writeMiss(file: File) {
        runCatching {
            file.parentFile?.mkdirs()

            file.writeText(
                JSONObject()
                    .put("version", 3)
                    .put("none", true)
                    .toString()
            )
        }
    }

    // ------------------------------------------------------------------
    // LETRA INCRUSTADA EN EL ARCHIVO
    // ------------------------------------------------------------------

    private fun readEmbedded(context: Context, track: AudioTrack): Lyrics? {
        var text: String? = null

        context.contentResolver.openInputStream(track.uri)?.use { raw ->
            val input = BufferedInputStream(raw, 8192)

            input.mark(16)
            val header = ByteArray(10)

            // MP3 (o FLAC con etiqueta ID3 al principio): letra en el frame USLT.
            if (readFully(input, header) &&
                String(header, 0, 3, Charsets.ISO_8859_1) == "ID3"
            ) {
                val tagSize = syncsafe(header, 6)

                if (tagSize in 1..8_000_000) {
                    val tag = ByteArray(tagSize)

                    if (readFully(input, tag)) {
                        text = parseId3Lyrics(header[3].toInt(), header[5].toInt(), tag)
                    }
                }
            } else {
                input.reset()
            }

            // FLAC: letra en los comentarios Vorbis.
            if (text == null) {
                val marker = ByteArray(4)

                if (readFully(input, marker) &&
                    String(marker, Charsets.ISO_8859_1) == "fLaC"
                ) {
                    text = readFlacLyrics(input)
                }
            }
        }

        val content = text?.trim()?.takeIf { it.isNotEmpty() } ?: return null

        return if (LrcParser.looksSynced(content)) {
            Lyrics(
                synced = LrcParser.parse(content).also { parsed ->
                parsed.forEach { line ->
                    android.util.Log.d(
                        "NocturneLyrics",
                        "LINE voice=${line.voiceId} " +
                            "start=${line.timeMs} end=${line.endTimeMs} " +
                            "text=${line.text}"
                    )

                    line.segments.forEach { segment ->
                        android.util.Log.d(
                            "NocturneLyrics",
                            "SEG voice=${segment.voiceId} " +
                                "start=${segment.startMs} end=${segment.endMs} " +
                                "text=${segment.text}"
                        )
                    }
                }
            },
                plain = LrcParser.stripTimestamps(content),
                source = "Archivo"
            )
        } else {
            Lyrics(emptyList(), content, "Archivo")
        }
    }

    private fun readFlacLyrics(input: InputStream): String? {
        while (true) {
            val header = ByteArray(4)

            if (!readFully(input, header)) return null

            val isLast = (header[0].toInt() and 0x80) != 0
            val type = header[0].toInt() and 0x7F

            val length = ((header[1].toInt() and 0xFF) shl 16) or
                ((header[2].toInt() and 0xFF) shl 8) or
                (header[3].toInt() and 0xFF)

            if (type == 4 && length in 8..4_000_000) {
                val data = ByteArray(length)

                return if (readFully(input, data)) parseVorbisComment(data) else null
            }

            skipFully(input, length.toLong())

            if (isLast) return null
        }
    }

    private fun parseVorbisComment(data: ByteArray): String? {
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)

        val vendorLength = buffer.getInt()

        if (vendorLength < 0 || vendorLength > buffer.remaining()) return null

        buffer.position(buffer.position() + vendorLength)

        if (buffer.remaining() < 4) return null

        val count = buffer.getInt()

        var found: String? = null

        for (index in 0 until count) {
            if (buffer.remaining() < 4) break

            val length = buffer.getInt()

            if (length < 0 || length > buffer.remaining()) break

            val bytes = ByteArray(length)
            buffer.get(bytes)

            val entry = String(bytes, Charsets.UTF_8)
            val separator = entry.indexOf('=')

            if (separator <= 0) continue

            val key = entry.substring(0, separator).uppercase()
            val value = entry.substring(separator + 1)

            if (key in LYRIC_KEYS && value.isNotBlank()) {
                // Si hay varias, se prefiere la sincronizada.
                if (found == null || LrcParser.looksSynced(value)) found = value
            }
        }

        return found
    }

    private val LYRIC_KEYS = setOf(
        "LYRICS",
        "UNSYNCEDLYRICS",
        "SYNCEDLYRICS",
        "LYRICS_SYNCED",
        "LYRICS_UNSYNCED"
    )

    private fun parseId3Lyrics(major: Int, flags: Int, tag: ByteArray): String? {
        var position = 0

        // Cabecera extendida (poco común): se salta.
        if ((flags and 0x40) != 0 && tag.size >= 4) {
            position = if (major == 4) {
                syncsafe(tag, 0)
            } else {
                be32(tag, 0) + 4
            }
        }

        while (position + 10 <= tag.size) {
            val id = String(tag, position, 4, Charsets.ISO_8859_1)

            if (id[0].code == 0) break

            val size = if (major == 4) {
                syncsafe(tag, position + 4)
            } else {
                be32(tag, position + 4)
            }

            val start = position + 10

            if (size <= 0 || start + size > tag.size) break

            if (id == "USLT") return decodeUslt(tag, start, size)

            position = start + size
        }

        return null
    }

    // Frame USLT: codificación (1), idioma (3), descriptor y texto.
    private fun decodeUslt(tag: ByteArray, start: Int, size: Int): String? {
        if (size < 5) return null

        val encoding = tag[start].toInt()
        val end = start + size

        var position = start + 4

        // El descriptor termina en un byte nulo (o dos en UTF-16).
        val wide = encoding == 1 || encoding == 2

        while (position < end) {
            if (wide) {
                if (position + 1 < end && tag[position].toInt() == 0 &&
                    tag[position + 1].toInt() == 0
                ) {
                    position += 2
                    break
                }

                position += 2
            } else {
                if (tag[position].toInt() == 0) {
                    position += 1
                    break
                }

                position += 1
            }
        }

        if (position >= end) return null

        val charset = when (encoding) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }

        return String(tag, position, end - position, charset).trimEnd('\u0000')
    }

    // ------------------------------------------------------------------
    // INTERNET (LRCLIB)
    // ------------------------------------------------------------------


    private fun fetchOnline(track: AudioTrack): Online {
        return try {
            val artist = LibraryOrganizer.getMainArtist(track)
            val seconds = track.duration / 1000.0

            val unknownAlbum = track.album.isBlank() ||
                track.album.contains("desconocido", ignoreCase = true)

            var query =
                "track_name=${encode(track.title)}&artist_name=${encode(artist)}"

            if (!unknownAlbum) {
                query += "&album_name=${encode(track.album)}"
            }

            if (seconds > 0) {
                query += "&duration=${seconds.toInt()}"
            }

            // 1. Primero intentamos la búsqueda exacta.
            httpGet("https://lrclib.net/api/get?$query")?.let { body ->
                val candidate = JSONObject(body)

                if (matchesTrack(track, candidate)) {
                    parseOnline(candidate)?.let { return it }
                }
            }

            // 2. Si no hay coincidencia fiable, buscamos alternativas.
            val searchBody = httpGet(
                "https://lrclib.net/api/search?track_name=${encode(track.title)}" +
                    "&artist_name=${encode(artist)}"
            ) ?: return Online.NotFound

            val results = JSONArray(searchBody)
            val validCandidates = mutableListOf<Online.Found>()

            for (index in 0 until results.length()) {
                val item = results.optJSONObject(index) ?: continue

                // Nunca procesamos letras de una grabación no verificada.
                if (!matchesTrack(track, item)) continue

                parseOnline(item)?.let { validCandidates.add(it) }
            }

            // La identidad ya fue comprobada. Ahora sí priorizamos
            // la sincronización: sílabas > palabras > líneas > texto.
            validCandidates.maxByOrNull {
                it.lyrics.syncLevel.ordinal
            } ?: Online.NotFound

        } catch (e: Exception) {
            Online.Failed
        }
    }

    private fun matchesTrack(
        track: AudioTrack,
        candidate: JSONObject
    ): Boolean {

        // Lyricsfile puede aportar metadatos adicionales.
        val lyricsFile = candidate.optString("lyricsfile")
            .takeIf { it.isNotBlank() && it != "null" }

        val document = lyricsFile?.let {
            LyricsFileParser.parse(it)
        }

        val candidateTitle = candidate.optString("trackName")
            .takeIf { it.isNotBlank() }
            ?: document?.metadata?.title
            ?: return false

        val candidateArtist = candidate.optString("artistName")
            .takeIf { it.isNotBlank() }
            ?: document?.metadata?.artist
            ?: return false

        // El título debe coincidir después de normalizar
        // mayúsculas, acentos y puntuación.
        if (normalizeIdentity(candidateTitle) !=
            normalizeIdentity(track.title)
        ) {
            return false
        }

        // Comparamos el artista principal, sin confundir
        // diferencias de puntuación en colaboraciones.
        if (normalizeArtist(candidateArtist) !=
            normalizeArtist(LibraryOrganizer.getMainArtist(track))
        ) {
            return false
        }

        // Sin duración verificable no podemos confirmar
        // suficientemente que sea la misma grabación.
        if (track.duration <= 0L) return false

        val candidateDuration = candidate.optDouble("duration", -1.0)
            .takeIf { it.isFinite() && it > 0.0 }
            ?: document?.metadata?.durationMs?.let {
                it / 1000.0
            }
            ?: return false

        val localDuration = track.duration / 1000.0

        // Toleramos pequeñas diferencias de redondeo,
        // pero no duraciones claramente distintas.
        if (abs(candidateDuration - localDuration) > 3.0) {
            return false
        }

        return true
    }

    private fun normalizeIdentity(value: String): String {
        val normalized = Normalizer.normalize(
            value,
            Normalizer.Form.NFD
        )

        return normalized
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun normalizeArtist(value: String): String {
        // Eliminamos únicamente los créditos de invitados.
        // No eliminamos nombres de versiones ni otros términos.
        val mainArtist = value.replace(
            Regex(
                "(?i)\\s+(?:feat\\.?|ft\\.?|featuring)\\s+.*$"
            ),
            ""
        )

        return normalizeIdentity(mainArtist)
    }


        private fun parseOnline(json: JSONObject): Online.Found? {

            // 1. Lyricsfile: formato más completo, con sincronización por palabra.
            val lyricsFile = json.optString("lyricsfile")
                .takeIf { it.isNotBlank() && it != "null" }

            if (lyricsFile != null) {
                val document = LyricsFileParser.parse(lyricsFile)

                if (document != null) {
                    return Online.Found(
                        lyrics = document.lyrics,
                        lyricsFileMetadata = document.metadata
                    )
                }
            }

            // 2. Letra instrumental.
            if (json.optBoolean("instrumental", false)) {
                return Online.Found(
                    Lyrics(
                        synced = emptyList(),
                        plain = "♪ Instrumental ♪",
                        source = "LRCLIB",
                        syncLevel = LyricsSyncLevel.NONE,
                        sourceFormat = LyricsSourceFormat.PLAIN
                    )
                )
            }

            // 3. LRC tradicional.
            val synced = json.optString("syncedLyrics")
                .takeIf { it.isNotBlank() && it != "null" }

            // 4. Texto sin sincronización.
            val plain = json.optString("plainLyrics")
                .takeIf { it.isNotBlank() && it != "null" }

            val lines = synced?.let {
                LrcParser.parse(it)
            }.orEmpty()

            if (lines.isEmpty() && plain == null) return null

            val lyrics = Lyrics(
                synced = lines,
                plain = plain ?: synced?.let {
                    LrcParser.stripTimestamps(it)
                },
                source = "LRCLIB",
                syncLevel = if (lines.isNotEmpty()) {
                    LyricsSyncLevel.LINE
                } else {
                    LyricsSyncLevel.NONE
                },
                sourceFormat = if (lines.isNotEmpty()) {
                    LyricsSourceFormat.LRC
                } else {
                    LyricsSourceFormat.PLAIN
                }
            )

            return Online.Found(lyrics)
        }

    // Devuelve el contenido si la respuesta es 200 y null si no existe (404).
    // Cualquier otro problema lanza una excepción (fallo de red o del servidor).
    private fun httpGet(url: String): String? {
        val connection = URL(url).openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000

            connection.setRequestProperty(
                "User-Agent",
                "Nocturne/1.0 (reproductor de música para Android)"
            )

            return when (val code = connection.responseCode) {
                200 -> connection.inputStream.bufferedReader().use { it.readText() }
                404 -> null
                else -> throw IOException("HTTP $code")
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8")

    // ------------------------------------------------------------------
    // UTILIDADES
    // ------------------------------------------------------------------

    private fun readFully(input: InputStream, buffer: ByteArray): Boolean {
        var read = 0

        while (read < buffer.size) {
            val count = input.read(buffer, read, buffer.size - read)
            if (count < 0) return false
            read += count
        }

        return true
    }

    private fun skipFully(input: InputStream, bytes: Long) {
        var remaining = bytes

        while (remaining > 0) {
            val skipped = input.skip(remaining)

            if (skipped <= 0) {
                if (input.read() < 0) return
                remaining--
            } else {
                remaining -= skipped
            }
        }
    }

    private fun syncsafe(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    private fun be32(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 24) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
            (bytes[offset + 3].toInt() and 0xFF)
}
