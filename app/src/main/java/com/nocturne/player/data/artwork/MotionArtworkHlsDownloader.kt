package com.nocturne.player.data.artwork

import androidx.media3.common.MediaItem
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.offline.HlsDownloader
import androidx.media3.exoplayer.offline.Downloader
import com.nocturne.player.R
import kotlinx.coroutines.Dispatchers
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
            val mediaItem = MediaItem.Builder()
                .setUri(playlistUrl)
                .setStreamKeys(streamKeys)
                .build()

            val downloader = HlsDownloader.Factory(
                storage.cacheDataSourceFactory
            ).create(mediaItem)

            downloader.download(progressListener)
        }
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
}