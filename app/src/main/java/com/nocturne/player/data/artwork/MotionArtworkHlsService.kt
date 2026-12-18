package com.nocturne.player.data.artwork

import android.content.Context
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import com.nocturne.player.R
import kotlinx.coroutines.CancellationException
import java.io.IOException

@OptIn(UnstableApi::class)
class MotionArtworkHlsService(context: Context) {

    private val appContext = context.applicationContext
    private val api = MotionArtworkApi(appContext)
    private val inspector = MotionArtworkHlsVariantInspector(appContext)
    private val storage = MotionArtworkHlsStorage.getInstance(appContext)
    private val downloader = MotionArtworkHlsDownloader(storage)

    suspend fun prepare(
        artist: String,
        album: String,
        targetWidth: Int,
        targetHeight: Int
    ): MotionArtworkHlsState {

        if (artist.isBlank() || album.isBlank()) {
            return MotionArtworkHlsState.Unavailable
        }

        return try {
            val cachedEntry = storage.getCacheEntry(artist, album)

            if (cachedEntry != null) {

                val cachedStreamKey = StreamKey(
                    0,
                    HlsMultivariantPlaylist.GROUP_INDEX_VARIANT,
                    cachedEntry.variantIndex
                )

                val cachedStreamKeys = listOf(cachedStreamKey)

                if (
                    downloader.isCompleteInCache(
                        playlistUrl = cachedEntry.playlistUrl,
                        streamKeys = cachedStreamKeys
                    )
                ) {
                    return MotionArtworkHlsState.Ready(
                        playlistUrl = cachedEntry.playlistUrl,
                        streamKeys = cachedStreamKeys
                    )
                } else {
                    storage.removeCacheEntry(artist, album)
                }
            }

            val artwork = when (
                val result = api.search(artist, album)
            ) {
                is MotionArtworkApi.Result.Success -> result.response
                MotionArtworkApi.Result.NotFound ->
                    return MotionArtworkHlsState.Unavailable
                MotionArtworkApi.Result.NetworkError ->
                    return MotionArtworkHlsState.Failed(
                        message = appContext.getString(
                            R.string.motion_hls_network_error
                        ),
                        isNetworkError = true
                    )
            }

            val variants = inspector.inspect(artwork.url)

            if (variants.isEmpty()) {
                return MotionArtworkHlsState.Unavailable
            }

            val supportedCodecs = setOf("avc")

            val selected = inspector.selectBestVariant(
                variants = variants,
                targetWidth = targetWidth,
                targetHeight = targetHeight,
                supportedCodecs = supportedCodecs
            ) ?: return MotionArtworkHlsState.Unavailable

            val streamKeys = listOf(selected.streamKey)

            downloader.download(
                playlistUrl = artwork.url,
                streamKeys = streamKeys
            )

            storage.saveCacheEntry(
                MotionArtworkHlsCacheEntry(
                    artist = artist.trim(),
                    album = album.trim(),
                    playlistUrl = artwork.url,
                    variantUrl = selected.url,
                    variantIndex = selected.index,
                    downloadedAt = System.currentTimeMillis()
                )
            )

            MotionArtworkHlsState.Ready(
                playlistUrl = artwork.url,
                streamKeys = streamKeys
            )

        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            val networkError = error is IOException ||
                error.cause is IOException

            MotionArtworkHlsState.Failed(
                message = if (networkError) {
                    appContext.getString(R.string.motion_hls_network_error)
                } else {
                    error.message
                        ?: appContext.getString(R.string.motion_artwork_error)
                },
                isNetworkError = networkError
            )
        }
    }
}
