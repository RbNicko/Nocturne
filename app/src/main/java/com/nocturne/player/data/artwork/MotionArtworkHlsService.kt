package com.nocturne.player.data.artwork

import android.content.Context
import androidx.media3.common.StreamKey
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist
import kotlinx.coroutines.CancellationException

@OptIn(UnstableApi::class)
class MotionArtworkHlsService(context: Context) {

    private val api = MotionArtworkApi()
    private val inspector = MotionArtworkHlsVariantInspector(context.applicationContext)
    private val storage = MotionArtworkHlsStorage.getInstance(context)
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
                if (storage.isCacheEntryAvailable(cachedEntry)) {

                    val cachedStreamKey = StreamKey(
                        0,
                        HlsMultivariantPlaylist.GROUP_INDEX_VARIANT,
                        cachedEntry.variantIndex
                    )

                    return MotionArtworkHlsState.Ready(
                        playlistUrl = cachedEntry.playlistUrl,
                        streamKeys = listOf(cachedStreamKey)
                    )

                } else {
                    storage.removeCacheEntry(artist, album)
                }
            }

            val artwork = api.search(artist, album)
                ?: return MotionArtworkHlsState.Unavailable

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

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MotionArtworkHlsState.Failed(
                message = e.message
            )
        }
    }
}