package com.nocturne.player.data.artwork

import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.UriUtil
import androidx.media3.datasource.DataSourceInputStream
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.exoplayer.hls.offline.HlsDownloader
import androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylist
import androidx.media3.exoplayer.hls.playlist.HlsPlaylistParser
import androidx.media3.exoplayer.offline.Downloader
import com.nocturne.player.R
import com.nocturne.player.data.NetworkPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(UnstableApi::class)
class MotionArtworkHlsDownloader(
    private val storage: MotionArtworkHlsStorage
) {

    suspend fun download(
        playlistUrl: String,
        streamKeys: List<StreamKey>,
        progressListener: Downloader.ProgressListener? = null
    ) {
        require(playlistUrl.isNotBlank()) {
            storage.appContext.getString(R.string.hls_error_empty_url)
        }

        require(streamKeys.isNotEmpty()) {
            storage.appContext.getString(R.string.hls_error_no_variants)
        }

        withContext(Dispatchers.IO) {
            var lastError: Exception? = null
            var attempt = 0

            while (attempt < MAX_DOWNLOAD_ATTEMPTS) {
                try {
                    val mediaItem = MediaItem.Builder()
                        .setUri(playlistUrl)
                        .setStreamKeys(streamKeys)
                        .build()

                    val downloader = HlsDownloader.Factory(
                        storage.cacheDataSourceFactory
                    ).create(mediaItem)

                    downloader.download(progressListener)
                    return@withContext
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    lastError = error
                    attempt++

                    if (attempt < MAX_DOWNLOAD_ATTEMPTS) {
                        delay(NetworkPolicy.INITIAL_BACKOFF_MS * attempt)
                    }
                }
            }

            throw lastError
                ?: IllegalStateException(
                    storage.appContext.getString(R.string.motion_artwork_error)
                )
        }
    }

    suspend fun isCompleteInCache(
        playlistUrl: String,
        streamKeys: List<StreamKey>
    ): Boolean {
        require(playlistUrl.isNotBlank()) {
            storage.appContext.getString(R.string.hls_error_empty_url)
        }

        require(streamKeys.isNotEmpty()) {
            storage.appContext.getString(R.string.hls_error_no_variants)
        }

        return withContext(Dispatchers.IO) {
            try {
                val masterPlaylist = readPlaylistFromCache(playlistUrl)
                    as? HlsMultivariantPlaylist
                    ?: return@withContext false

                val selectedKey = streamKeys.singleOrNull()
                    ?: return@withContext false

                if (
                    selectedKey.groupIndex !=
                    HlsMultivariantPlaylist.GROUP_INDEX_VARIANT
                ) {
                    return@withContext false
                }

                val variant = masterPlaylist.variants.getOrNull(
                    selectedKey.streamIndex
                ) ?: return@withContext false

                val mediaPlaylistUrl = variant.url.toString()

                val mediaPlaylist = readPlaylistFromCache(mediaPlaylistUrl)
                    as? HlsMediaPlaylist
                    ?: return@withContext false

                if (mediaPlaylist.segments.isEmpty()) {
                    return@withContext false
                }

                mediaPlaylist.segments.all { segment ->
                    isSegmentCached(
                        baseUri = mediaPlaylistUrl,
                        segment = segment
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                false
            }
        }
    }

    private fun readPlaylistFromCache(
        playlistUrl: String
    ): HlsPlaylist? {
        return try {
            val uri = Uri.parse(playlistUrl)

            val cacheOnlyFactory = CacheDataSource.Factory()
                .setCache(storage.cache)
                .setCacheKeyFactory(CacheKeyFactory.DEFAULT)
                .setCacheWriteDataSinkFactory(null)
                .setUpstreamDataSourceFactory(null)

            val dataSource = cacheOnlyFactory.createDataSource()

            DataSourceInputStream(
                dataSource,
                DataSpec(uri)
            ).use { input ->
                input.open()

                HlsPlaylistParser().parse(
                    uri,
                    input
                )
            }
        } catch (error: Exception) {
            null
        }
    }

    private fun isResourceCached(
        uri: Uri,
        position: Long = 0L,
        length: Long = C.LENGTH_UNSET.toLong()
    ): Boolean {
        val dataSpec = DataSpec.Builder()
            .setUri(uri)
            .setPosition(position)
            .setLength(length)
            .build()

        val cacheKey = CacheKeyFactory.DEFAULT.buildCacheKey(dataSpec)

        val contentMetadata = storage.cache.getContentMetadata(cacheKey)
        val contentLength = ContentMetadata.getContentLength(contentMetadata)

        val actualLength = if (length != C.LENGTH_UNSET.toLong()) {
            length
        } else {
            if (contentLength == C.LENGTH_UNSET.toLong()) {
                return false
            }

            (contentLength - position).coerceAtLeast(0L)
        }

        return storage.cache.isCached(
            cacheKey,
            position,
            actualLength
        )
    }

    private fun isSegmentCached(
        baseUri: String,
        segment: HlsMediaPlaylist.SegmentBase
    ): Boolean {
        val segmentUri = UriUtil.resolveToUri(
            baseUri,
            segment.url
        )

        if (
            !isResourceCached(
                uri = segmentUri,
                position = segment.byteRangeOffset,
                length = segment.byteRangeLength
            )
        ) {
            return false
        }

        val initializationSegment = segment.initializationSegment

        if (
            initializationSegment != null &&
            !isSegmentCached(baseUri, initializationSegment)
        ) {
            return false
        }

        val encryptionKeyUri = segment.fullSegmentEncryptionKeyUri

        if (encryptionKeyUri != null) {
            val keyUri = UriUtil.resolveToUri(
                baseUri,
                encryptionKeyUri
            )

            if (!isResourceCached(keyUri)) {
                return false
            }
        }

        return true
    }

    suspend fun remove(
        playlistUrl: String,
        streamKeys: List<StreamKey>
    ) {
        require(playlistUrl.isNotBlank()) {
            storage.appContext.getString(R.string.hls_error_empty_url)
        }

        require(streamKeys.isNotEmpty()) {
            storage.appContext.getString(R.string.hls_error_no_variants)
        }

        withContext(Dispatchers.IO) {
            val mediaItem = MediaItem.Builder()
                .setUri(playlistUrl)
                .setStreamKeys(streamKeys)
                .build()

            val downloader = HlsDownloader.Factory(
                storage.cacheDataSourceFactory
            ).create(mediaItem)

            downloader.remove()
        }
    }

    private companion object {
        const val MAX_DOWNLOAD_ATTEMPTS = 2
    }
}
