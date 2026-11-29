package com.nocturne.player.data

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Calidad real de un archivo de audio, leída del propio archivo.
 */
data class AudioQualityInfo(
    val codec: String,
    val lossless: Boolean,
    val sampleRateHz: Int?,
    val bitDepth: Int?,
    val channels: Int?,
    val bitrateKbps: Int?,
    val fileSizeBytes: Long?
) {

    // "Hi-Res": sin pérdida y por encima de la calidad de un CD (16 bit / 44,1 kHz).
    val isHiRes: Boolean
        get() = lossless &&
            ((bitDepth ?: 0) > 16 || (sampleRateHz ?: 0) > 44_100)

    val categoryLabel: String
        get() = when {
            isHiRes -> "Hi-Res Lossless"
            lossless -> "Lossless"
            else -> "Con pérdida"
        }

    /** Texto corto para la etiqueta del reproductor. */
    val shortLabel: String
        get() {
            if (!lossless) {
                val bitrate = bitrateKbps?.let { "$it kbps" }
                return listOfNotNull(codec, bitrate).joinToString(" • ")
            }

            val rate = sampleRateHz?.let { formatKhz(it) }

            val detail = when {
                bitDepth != null && rate != null -> "$bitDepth/${rate}kHz"
                rate != null -> "${rate}kHz"
                else -> codec
            }

            return "$categoryLabel • $detail"
        }
}

/** 44100 -> "44.1", 48000 -> "48", 96000 -> "96". */
fun formatKhz(hz: Int): String =
    (hz / 1000.0).toString().trimEnd('0').trimEnd('.')

object AudioQualityReader {

    private val cache = ConcurrentHashMap<Long, AudioQualityInfo>()

    suspend fun read(
        context: Context,
        track: AudioTrack
    ): AudioQualityInfo = withContext(Dispatchers.IO) {

        cache[track.id]?.let { return@withContext it }

        val info = runCatching { readFile(context, track) }.getOrNull()
            ?: fallback(track)

        cache[track.id] = info
        info
    }

    // Lo poco que sabemos si no se pudo leer el archivo.
    private fun fallback(track: AudioTrack) = AudioQualityInfo(
        codec = track.audioFormat ?: "Audio",
        lossless = track.audioQuality?.contains(
            "lossless",
            ignoreCase = true
        ) == true,
        sampleRateHz = null,
        bitDepth = null,
        channels = null,
        bitrateKbps = null,
        fileSizeBytes = null
    )

    private fun readFile(context: Context, track: AudioTrack): AudioQualityInfo {
        val size = querySize(context, track)

        var flacOrWav: AudioQualityInfo? = null

        context.contentResolver.openInputStream(track.uri)?.use { raw ->
            val input = BufferedInputStream(raw, 8192)

            // Si el archivo empieza con una etiqueta ID3, se salta.
            input.mark(16)
            val id3 = ByteArray(10)

            if (readFully(input, id3) && String(id3, 0, 3, Charsets.ISO_8859_1) == "ID3") {
                val tagSize = syncsafe(id3, 6)
                skipFully(input, tagSize.toLong())
            } else {
                input.reset()
            }

            val marker = ByteArray(4)

            if (readFully(input, marker)) {
                when (String(marker, Charsets.ISO_8859_1)) {
                    "fLaC" -> flacOrWav = parseFlac(input, size)
                    "RIFF" -> flacOrWav = parseWav(input, size, track.duration)
                }
            }
        }

        return flacOrWav ?: readWithExtractor(context, track, size)
    }

    // ------------------------------------------------------------------
    // FLAC: la información está en el bloque STREAMINFO (siempre el primero)
    // ------------------------------------------------------------------

    private fun parseFlac(input: InputStream, size: Long?): AudioQualityInfo? {
        val block = ByteArray(4 + 34)

        if (!readFully(input, block)) return null

        // Bytes 10..17 del bloque de datos: frecuencia (20 bits),
        // canales (3 bits) y profundidad de bits (5 bits).
        val d = 4 + 10

        val sampleRate = ((block[d].toInt() and 0xFF) shl 12) or
            ((block[d + 1].toInt() and 0xFF) shl 4) or
            ((block[d + 2].toInt() and 0xFF) shr 4)

        val channels = ((block[d + 2].toInt() shr 1) and 0x07) + 1

        val bitDepth = (((block[d + 2].toInt() and 0x01) shl 4) or
            ((block[d + 3].toInt() and 0xFF) shr 4)) + 1

        if (sampleRate <= 0) return null

        return AudioQualityInfo(
            codec = "FLAC",
            lossless = true,
            sampleRateHz = sampleRate,
            bitDepth = bitDepth,
            channels = channels,
            bitrateKbps = null,
            fileSizeBytes = size
        )
    }

    // ------------------------------------------------------------------
    // WAV: la información está en el bloque "fmt "
    // ------------------------------------------------------------------

    private fun parseWav(
        input: InputStream,
        size: Long?,
        durationMs: Long
    ): AudioQualityInfo? {
        val riffRest = ByteArray(8)
        if (!readFully(input, riffRest)) return null

        repeat(32) {
            val chunkHeader = ByteArray(8)
            if (!readFully(input, chunkHeader)) return null

            val id = String(chunkHeader, 0, 4, Charsets.ISO_8859_1)
            val chunkSize = le32(chunkHeader, 4)

            if (id == "fmt " && chunkSize >= 16) {
                val fmt = ByteArray(16)
                if (!readFully(input, fmt)) return null

                val channels = le16(fmt, 2)
                val sampleRate = le32(fmt, 4)
                val bitDepth = le16(fmt, 14)

                val bitrate = if (durationMs > 0 && size != null) {
                    (size * 8 / durationMs).toInt()
                } else {
                    sampleRate * bitDepth * channels / 1000
                }

                return AudioQualityInfo(
                    codec = "WAV",
                    lossless = true,
                    sampleRateHz = sampleRate,
                    bitDepth = bitDepth,
                    channels = channels,
                    bitrateKbps = bitrate,
                    fileSizeBytes = size
                )
            }

            // Los bloques se alinean a bytes pares.
            skipFully(input, (chunkSize + (chunkSize and 1)).toLong())
        }

        return null
    }

    // ------------------------------------------------------------------
    // Resto de formatos (MP3, AAC, ALAC, Ogg...): se pregunta al sistema
    // ------------------------------------------------------------------

    private fun readWithExtractor(
        context: Context,
        track: AudioTrack,
        size: Long?
    ): AudioQualityInfo {

        var mime = ""
        var sampleRate: Int? = null
        var channels: Int? = null
        var bitrate: Int? = null

        val extractor = MediaExtractor()

        try {
            extractor.setDataSource(context, track.uri, null)

            for (index in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(index)
                val trackMime = format.getString(MediaFormat.KEY_MIME).orEmpty()

                if (trackMime.startsWith("audio/")) {
                    mime = trackMime

                    if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }

                    if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                        channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    }

                    if (format.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        bitrate = format.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                    }

                    break
                }
            }
        } finally {
            extractor.release()
        }

        var bitDepth: Int? = null

        val retriever = MediaMetadataRetriever()

        try {
            retriever.setDataSource(context, track.uri)

            if (bitrate == null) {
                bitrate = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)
                    ?.toIntOrNull()
                    ?.div(1000)
            }

            // Estos dos datos existen desde Android 12.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (sampleRate == null) {
                    sampleRate = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)
                        ?.toIntOrNull()
                }

                bitDepth = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITS_PER_SAMPLE)
                    ?.toIntOrNull()
            }
        } catch (e: Exception) {
            // Se conserva lo que ya se pudo leer.
        } finally {
            retriever.release()
        }

        val codec = when (mime) {
            "audio/mpeg" -> "MP3"
            "audio/mp4a-latm" -> "AAC"
            "audio/alac" -> "ALAC"
            "audio/flac" -> "FLAC"
            "audio/vorbis" -> "Vorbis"
            "audio/opus" -> "Opus"
            "audio/raw" -> "WAV"
            else -> track.audioFormat ?: "Audio"
        }

        val lossless = mime == "audio/alac" ||
            mime == "audio/flac" ||
            mime == "audio/raw"

        // Si el sistema no informó la tasa de bits, se calcula con el tamaño.
        if (bitrate == null && size != null && track.duration > 0) {
            bitrate = (size * 8 / track.duration).toInt()
        }

        return AudioQualityInfo(
            codec = codec,
            lossless = lossless,
            sampleRateHz = sampleRate,
            bitDepth = if (lossless) bitDepth else null,
            channels = channels,
            bitrateKbps = bitrate,
            fileSizeBytes = size
        )
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------

    private fun querySize(context: Context, track: AudioTrack): Long? =
        runCatching {
            context.contentResolver.query(
                track.uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getLong(0) else null
            }
        }.getOrNull()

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

    private fun le16(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun le32(bytes: ByteArray, offset: Int): Int =
        le16(bytes, offset) or (le16(bytes, offset + 2) shl 16)
}