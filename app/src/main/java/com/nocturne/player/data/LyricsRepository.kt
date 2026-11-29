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
        data class Found(val lyrics: Lyrics) : Online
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

        if (cached is CacheEntry.Hit) return@withContext cached.lyrics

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

            if (json.optBoolean("none", false)) {
                CacheEntry.Miss(file.lastModified())
            } else {
                val array = json.optJSONArray("synced") ?: JSONArray()

                val lines = (0 until array.length()).map { index ->
                    val item = array.getJSONObject(index)
                    LyricLine(item.getLong("t"), item.getString("l"))
                }

                CacheEntry.Hit(
                    Lyrics(
                        synced = lines,
                        plain = if (json.isNull("plain")) null else json.optString("plain"),
                        source = json.optString("source", "")
                    )
                )
            }
        }.getOrNull()
    }

    private fun writeCache(file: File, lyrics: Lyrics) {
        runCatching {
            file.parentFile?.mkdirs()

            val array = JSONArray()

            lyrics.synced.forEach { line ->
                array.put(
                    JSONObject()
                        .put("t", line.timeMs)
                        .put("l", line.text)
                )
            }

            val json = JSONObject()
                .put("synced", array)
                .put("plain", lyrics.plain ?: JSONObject.NULL)
                .put("source", lyrics.source)

            file.writeText(json.toString())
        }
    }

    private fun writeMiss(file: File) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(JSONObject().put("none", true).toString())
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
                synced = LrcParser.parse(content),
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
            val seconds = (track.duration / 1000L).toInt()

            val unknownAlbum = track.album.isBlank() ||
                track.album.contains("desconocido", ignoreCase = true)

            var query = "track_name=${encode(track.title)}&artist_name=${encode(artist)}"

            if (!unknownAlbum) query += "&album_name=${encode(track.album)}"
            if (seconds > 0) query += "&duration=$seconds"

            // Primero la búsqueda exacta.
            httpGet("https://lrclib.net/api/get?$query")?.let { body ->
                parseOnline(JSONObject(body))?.let { return Online.Found(it) }
            }

            // Si no, una búsqueda más flexible.
            val searchBody = httpGet(
                "https://lrclib.net/api/search?track_name=${encode(track.title)}" +
                    "&artist_name=${encode(artist)}"
            ) ?: return Online.NotFound

            val results = JSONArray(searchBody)

            var best: JSONObject? = null

            for (index in 0 until results.length()) {
                val item = results.optJSONObject(index) ?: continue
                val duration = item.optDouble("duration", -1.0)

                if (seconds > 0 && duration > 0 && abs(duration - seconds) <= 3.0) {
                    best = item
                    break
                }

                if (best == null) best = item
            }

            val lyrics = best?.let { parseOnline(it) }

            if (lyrics != null) Online.Found(lyrics) else Online.NotFound

        } catch (e: Exception) {
            Online.Failed
        }
    }

    private fun parseOnline(json: JSONObject): Lyrics? {
        if (json.optBoolean("instrumental", false)) {
            return Lyrics(emptyList(), "♪ Instrumental ♪", "LRCLIB")
        }

        val synced = if (json.isNull("syncedLyrics")) {
            null
        } else {
            json.optString("syncedLyrics").takeIf { it.isNotBlank() }
        }

        val plain = if (json.isNull("plainLyrics")) {
            null
        } else {
            json.optString("plainLyrics").takeIf { it.isNotBlank() }
        }

        val lines = synced?.let { LrcParser.parse(it) }.orEmpty()

        if (lines.isEmpty() && plain == null) return null

        return Lyrics(
            synced = lines,
            plain = plain ?: synced?.let { LrcParser.stripTimestamps(it) },
            source = "LRCLIB"
        )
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