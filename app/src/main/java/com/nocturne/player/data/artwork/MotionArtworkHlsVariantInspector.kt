package com.nocturne.player.data.artwork

import android.content.Context
import android.net.Uri
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParser
import com.nocturne.player.R
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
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
    ): List<MotionArtworkHlsVariant> = withContext(Dispatchers.IO) {

        require(playlistUrl.isNotBlank()) {
            context.getString(R.string.hls_error_empty_url)
        }

        val connection = URL(playlistUrl)
            .openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty(
                "Accept",
                "application/vnd.apple.mpegurl, application/x-mpegURL, */*"
            )

            if (connection.responseCode !in 200..299) {
                throw IllegalStateException(
                    context.getString(R.string.hls_error_http, connection.responseCode)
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