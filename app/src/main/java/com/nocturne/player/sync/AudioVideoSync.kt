package com.nocturne.player.sync

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Finds the time offset between an audio file and a video file by comparing
 * the spectral fingerprint (band energy envelope) of both audio tracks.
 *
 * Heavy work (decoding and FFT) runs on the IO dispatcher, only for a short
 * window at the start of each file, and results are cached in memory.
 */
object AudioVideoSync {

    private const val TARGET_SAMPLE_RATE = 16_000
    private const val MAX_DECODE_MS = 30_000L
    private const val FFT_SIZE = 512
    private const val HOP_SIZE = 512
    private const val HOP_MS = HOP_SIZE * 1000f / TARGET_SAMPLE_RATE
    private const val BAND_COUNT = 16
    private const val MIN_HZ = 80f
    private const val MAX_HZ = 6_000f
    private const val MAX_LAG_MS = 20_000L
    private const val MIN_OVERLAP_FRAMES = 48
    private const val MIN_CONFIDENCE = 0.20f
    private const val CACHE_LIMIT = 64

    private val cache = ConcurrentHashMap<String, Long>()

    fun cachedOffset(cacheKey: String): Long? = cache[cacheKey]

    /**
     * Returns the offset in milliseconds that must be subtracted from the
     * audio position to get the aligned video position
     * (videoPosition = audioPosition - offset).
     * Returns 0 when no reliable match is found.
     */
    suspend fun findOffset(
        context: Context,
        audioUri: Uri,
        videoUri: Uri,
        cacheKey: String
    ): Long {
        if (audioUri == videoUri) return 0L

        cache[cacheKey]?.let { return it }

        val result = try {
            withContext(Dispatchers.IO) {
                val audioSpectrum = decodeSpectrum(context, audioUri)
                val videoSpectrum = decodeSpectrum(context, videoUri)

                if (audioSpectrum == null || videoSpectrum == null) {
                    null
                } else {
                    crossCorrelate(audioSpectrum, videoSpectrum)
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            null
        }

        val offset = result ?: 0L
        if (cache.size >= CACHE_LIMIT) cache.clear()
        cache[cacheKey] = offset
        return offset
    }

    private class Spectrum(
        val values: FloatArray,
        val frames: Int
    )

    private suspend fun decodeSpectrum(context: Context, uri: Uri): Spectrum? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(context, uri, null)

            var trackIndex = -1
            var format: MediaFormat? = null

            for (index in 0 until extractor.trackCount) {
                val candidate = extractor.getTrackFormat(index)
                val mime = candidate.getString(MediaFormat.KEY_MIME)
                if (mime != null && mime.startsWith("audio/")) {
                    trackIndex = index
                    format = candidate
                    break
                }
            }

            if (trackIndex < 0 || format == null) return null

            extractor.selectTrack(trackIndex)

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val sourceSampleRate = format
                .getInteger(MediaFormat.KEY_SAMPLE_RATE)
                .coerceAtLeast(1)
            val sourceChannels = format
                .getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                .coerceAtLeast(1)

            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder

            decoder.configure(format, null, null, 0)
            decoder.start()

            val maxSamples = (TARGET_SAMPLE_RATE * (MAX_DECODE_MS / 1000L)).toInt()
            var samples = FloatArray(maxSamples.coerceAtMost(TARGET_SAMPLE_RATE * 32))
            var sampleCount = 0

            val step = TARGET_SAMPLE_RATE.toDouble() / sourceSampleRate.toDouble()
            var phase = 0.0
            var bucketSum = 0.0
            var bucketCount = 0

            fun pushSample(value: Float) {
                bucketSum += value.toDouble()
                bucketCount++
                phase += step

                while (phase >= 1.0 && sampleCount < maxSamples) {
                    if (bucketCount > 0) {
                        if (sampleCount >= samples.size) {
                            samples = samples.copyOf(
                                (samples.size * 2).coerceAtMost(maxSamples)
                            )
                        }
                        samples[sampleCount++] = (bucketSum / bucketCount).toFloat()
                    }
                    bucketSum = 0.0
                    bucketCount = 0
                    phase -= 1.0
                }
            }

            val bufferInfo = MediaCodec.BufferInfo()
            val maxUs = MAX_DECODE_MS * 1000L
            var inputDone = false
            var outputDone = false
            var iterations = 0

            while (!outputDone && sampleCount < maxSamples && iterations < 2_000_000) {
                iterations++
                coroutineContext.ensureActive()

                if (!inputDone) {
                    val inputIndex = decoder.dequeueInputBuffer(5_000L)

                    if (inputIndex >= 0) {
                        val inputBuffer = decoder.getInputBuffer(inputIndex)

                        if (inputBuffer != null) {
                            val sampleSize = extractor.readSampleData(inputBuffer, 0)
                            val sampleTimeUs = extractor.sampleTime

                            if (sampleSize < 0 || sampleTimeUs < 0L || sampleTimeUs >= maxUs) {
                                decoder.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(
                                    inputIndex,
                                    0,
                                    sampleSize,
                                    sampleTimeUs,
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }
                }

                val outputIndex = decoder.dequeueOutputBuffer(bufferInfo, 5_000L)

                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit

                    outputIndex >= 0 -> {
                        val outputBuffer = decoder.getOutputBuffer(outputIndex)

                        if (
                            outputBuffer != null &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            bufferInfo.size > 0
                        ) {
                            val outputFormat = decoder.outputFormat
                            val pcmEncoding = if (
                                outputFormat.containsKey(MediaFormat.KEY_PCM_ENCODING)
                            ) {
                                outputFormat.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            } else {
                                2 // ENCODING_PCM_16BIT
                            }
                            val channels = if (
                                outputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)
                            ) {
                                outputFormat
                                    .getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                    .coerceAtLeast(1)
                            } else {
                                sourceChannels
                            }

                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            outputBuffer.order(ByteOrder.LITTLE_ENDIAN)

                            if (pcmEncoding == 4) { // ENCODING_PCM_FLOAT
                                val floatBuffer = outputBuffer.asFloatBuffer()
                                val total = floatBuffer.remaining()
                                var i = 0

                                while (i + channels <= total) {
                                    var sum = 0f
                                    for (channel in 0 until channels) {
                                        sum += floatBuffer.get(i + channel)
                                    }
                                    pushSample(sum / channels)
                                    i += channels
                                }
                            } else {
                                val shortBuffer = outputBuffer.asShortBuffer()
                                val total = shortBuffer.remaining()
                                var i = 0

                                while (i + channels <= total) {
                                    var sum = 0f
                                    for (channel in 0 until channels) {
                                        sum += shortBuffer.get(i + channel) / 32768f
                                    }
                                    pushSample(sum / channels)
                                    i += channels
                                }
                            }
                        }

                        decoder.releaseOutputBuffer(outputIndex, false)

                        if (
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 ||
                            bufferInfo.presentationTimeUs >= maxUs
                        ) {
                            outputDone = true
                        }
                    }
                }
            }

            return computeSpectrum(samples, sampleCount)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun computeSpectrum(samples: FloatArray, count: Int): Spectrum? {
        if (count < FFT_SIZE * 2) return null

        val frames = ((count - FFT_SIZE) / HOP_SIZE) + 1
        if (frames < 8) return null

        val window = FloatArray(FFT_SIZE) { index ->
            (0.5 - 0.5 * cos(2.0 * PI * index / (FFT_SIZE - 1))).toFloat()
        }
        val real = FloatArray(FFT_SIZE)
        val imaginary = FloatArray(FFT_SIZE)
        val values = FloatArray(frames * BAND_COUNT)
        val bandStart = IntArray(BAND_COUNT)
        val bandEnd = IntArray(BAND_COUNT)

        val binHz = TARGET_SAMPLE_RATE.toFloat() / FFT_SIZE
        val ratio = MAX_HZ / MIN_HZ
        val maxBin = FFT_SIZE / 2 - 1

        for (band in 0 until BAND_COUNT) {
            val lowHz = MIN_HZ * ratio.pow(band.toFloat() / BAND_COUNT)
            val highHz = MIN_HZ * ratio.pow((band + 1).toFloat() / BAND_COUNT)
            val start = ceil(lowHz / binHz).toInt().coerceIn(1, maxBin)
            val end = floor(highHz / binHz).toInt().coerceIn(start, maxBin)
            bandStart[band] = start
            bandEnd[band] = end
        }

        for (frame in 0 until frames) {
            val offset = frame * HOP_SIZE

            for (index in 0 until FFT_SIZE) {
                real[index] = samples[offset + index] * window[index]
                imaginary[index] = 0f
            }

            fft(real, imaginary)

            var mean = 0f
            val base = frame * BAND_COUNT

            for (band in 0 until BAND_COUNT) {
                var energy = 0f
                for (bin in bandStart[band]..bandEnd[band]) {
                    energy += real[bin] * real[bin] + imaginary[bin] * imaginary[bin]
                }
                val value = ln(1f + energy)
                values[base + band] = value
                mean += value
            }

            mean /= BAND_COUNT

            var variance = 0f
            for (band in 0 until BAND_COUNT) {
                val centered = values[base + band] - mean
                values[base + band] = centered
                variance += centered * centered
            }

            val norm = sqrt(variance)
            if (norm > 1e-4f) {
                for (band in 0 until BAND_COUNT) {
                    values[base + band] /= norm
                }
            } else {
                for (band in 0 until BAND_COUNT) {
                    values[base + band] = 0f
                }
            }
        }

        return Spectrum(values, frames)
    }

    private fun fft(real: FloatArray, imaginary: FloatArray) {
        val n = real.size

        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit

            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imaginary[i]
                imaginary[i] = imaginary[j]
                imaginary[j] = ti
            }
        }

        var length = 2
        while (length <= n) {
            val angle = -2.0 * PI / length
            val wReal = cos(angle).toFloat()
            val wImag = sin(angle).toFloat()
            val half = length shr 1

            var start = 0
            while (start < n) {
                var curReal = 1f
                var curImag = 0f

                for (k in 0 until half) {
                    val left = start + k
                    val right = left + half

                    val rightReal = real[right]
                    val rightImag = imaginary[right]
                    val tReal = rightReal * curReal - rightImag * curImag
                    val tImag = rightReal * curImag + rightImag * curReal

                    val leftReal = real[left]
                    val leftImag = imaginary[left]

                    real[left] = leftReal + tReal
                    imaginary[left] = leftImag + tImag
                    real[right] = leftReal - tReal
                    imaginary[right] = leftImag - tImag

                    val nextReal = curReal * wReal - curImag * wImag
                    curImag = curReal * wImag + curImag * wReal
                    curReal = nextReal
                }

                start += length
            }

            length = length shl 1
        }
    }

    private fun crossCorrelate(audio: Spectrum, video: Spectrum): Long? {
        val maxLagFrames = (MAX_LAG_MS / HOP_MS).toInt()
            .coerceAtMost(maxOf(audio.frames, video.frames) - 1)

        var bestScore = -1f
        var bestLag = 0

        for (lag in -maxLagFrames..maxLagFrames) {
            val start = maxOf(0, -lag)
            val end = minOf(audio.frames, video.frames - lag)
            val overlap = end - start

            if (overlap < MIN_OVERLAP_FRAMES) continue

            var dot = 0f
            var audioEnergy = 0f
            var videoEnergy = 0f

            for (frame in start until end) {
                val audioBase = frame * BAND_COUNT
                val videoBase = (frame + lag) * BAND_COUNT

                for (band in 0 until BAND_COUNT) {
                    val a = audio.values[audioBase + band]
                    val v = video.values[videoBase + band]
                    dot += a * v
                    audioEnergy += a * a
                    videoEnergy += v * v
                }
            }

            val denominator = sqrt(audioEnergy * videoEnergy)
            if (denominator <= 1e-5f) continue

            val score = dot / denominator
            if (score > bestScore) {
                bestScore = score
                bestLag = lag
            }
        }

        if (bestScore < MIN_CONFIDENCE) return null

        // Positive lag means the video content happens later than the audio.
        return -Math.round(bestLag * HOP_MS).toLong()
    }
}
