package com.nocturne.player.data.artwork

import android.content.Context
import android.net.Uri
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParser
import com.nocturne.player.R
import com.nocturne.player.data.NetworkPolicy
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class MotionArtworkHlsVariant(
    val index: Int,
    val url: String,
    val width: Int,
    val height: Int,
    val codecs: String?,
    val bitrate: Int,
    val streamKey: StreamKey
)

@UnstableApi
class MotionArtworkHlsVariantInspector(private val context: Context) {

    suspend fun inspect(
        playlistUrl: String
    ): List<MotionArtworkHlsVariant> {
        require(playlistUrl.isNotBlank()) {
            context.getString(R.string.hls_error_empty_url)
        }

        var lastError: IOException? = null

        for (attempt in 0 until NetworkPolicy.MAX_ATTEMPTS) {
            try {
                return inspectOnce(playlistUrl)
            } catch (error: CancellationException) {
                throw error
            } catch (error: IOException) {
                lastError = error

                if (attempt < NetworkPolicy.MAX_ATTEMPTS - 1) {
                    delay(NetworkPolicy.INITIAL_BACKOFF_MS * (attempt + 1))
                }
            }
        }

        throw lastError
            ?: IllegalStateException(context.getString(R.string.motion_artwork_error))
    }

    private suspend fun inspectOnce(
        playlistUrl: String
    ): List<MotionArtworkHlsVariant> = withContext(Dispatchers.IO) {

        val connection = URL(playlistUrl)
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = NetworkPolicy.HLS_CONNECT_TIMEOUT_MS
            connection.readTimeout = NetworkPolicy.HLS_READ_TIMEOUT_MS
            connection.setRequestProperty(
                "Accept",
                "application/vnd.apple.mpegurl, application/x-mpegURL, */*"
            )

            val responseCode = connection.responseCode

            if (responseCode !in 200..299) {
                if (
                    responseCode in 500..599 ||
                    responseCode == 408 ||
                    responseCode == 429
                ) {
                    throw IOException("HTTP $responseCode")
                }

                throw IllegalStateException(
                    context.getString(R.string.hls_error_http, responseCode)
                )
            }

            val playlist = connection.inputStream.use { input ->
                HlsPlaylistParser().parse(
                    Uri.parse(connection.url.toString()),
                    input
                )
            }

            val multivariantPlaylist =
                playlist as? HlsMultivariantPlaylist
                    ?: throw IllegalStateException(
                        context.getString(R.string.hls_error_master_missing)
                    )

            multivariantPlaylist.variants.mapIndexed { index, variant ->
                val format = variant.format

                MotionArtworkHlsVariant(
                    index = index,
                    url = variant.url.toString(),
                    width = format.width,
                    height = format.height,
                    codecs = format.codecs,
                    bitrate = format.averageBitrate,
                    streamKey = StreamKey(
                        0,
                        HlsMultivariantPlaylist.GROUP_INDEX_VARIANT,
                        index
                    )
                )
            }
        } finally {
            connection.disconnect()
        }
    }
fun selectBestVariant(
    variants: List<MotionArtworkHlsVariant>,
    targetWidth: Int,
    targetHeight: Int,
    supportedCodecs: Set<String>
): MotionArtworkHlsVariant? {

    require(targetWidth > 0 && targetHeight > 0) {
        context.getString(R.string.hls_error_cover_dimensions)
    }

    val compatibleVariants = variants.filter { variant ->

        val codecs = variant.codecs?.lowercase()
            ?: return@filter false

        val codecFamily = when {
            "avc1" in codecs || "avc3" in codecs -> "avc"
            "hvc1" in codecs || "hev1" in codecs -> "hevc"
            else -> null
        } ?: return@filter false

        if (codecFamily !in supportedCodecs) {
            return@filter false
        }

        if (variant.width <= 0 || variant.height <= 0) {
            return@filter false
        }

        MotionArtworkCodecSupport.supportsResolution(
            codecFamily = codecFamily,
            width = variant.width,
            height = variant.height
        )
    }

        if (compatibleVariants.isEmpty()) return null

        val sufficientVariants = compatibleVariants.filter { variant ->
            variant.width >= targetWidth &&
                variant.height >= targetHeight
        }

        return if (sufficientVariants.isNotEmpty()) {
            sufficientVariants.minWithOrNull(
                compareBy<MotionArtworkHlsVariant> {
                    it.width.toLong() * it.height
                }.thenByDescending {
                    it.bitrate
                }
            )
        } else {
            compatibleVariants.maxWithOrNull(
                compareBy<MotionArtworkHlsVariant> {
                    it.width.toLong() * it.height
                }.thenBy {
                    it.bitrate
                }
            )
        }
    }
}