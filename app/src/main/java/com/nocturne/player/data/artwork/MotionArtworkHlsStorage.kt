package com.nocturne.player.data.artwork

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import com.nocturne.player.R
import com.nocturne.player.data.NetworkPolicy
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@OptIn(UnstableApi::class)
class MotionArtworkHlsStorage private constructor(
    context: Context
) {

    internal val appContext = context.applicationContext

    private val artworkDirectory = File(
        appContext.filesDir,
        "motion_artwork"
    )

    private val cacheDirectory = File(
        artworkDirectory,
        "hls_cache"
    )

    private val indexFile = File(
        artworkDirectory,
        "hls_cache_index.json"
    )

    private val databaseProvider =
        StandaloneDatabaseProvider(appContext)

    val cache: SimpleCache by lazy {
        if (!cacheDirectory.exists()) {
            check(cacheDirectory.mkdirs()) {
                appContext.getString(R.string.hls_error_cache_dir)
            }
        }

        SimpleCache(
            cacheDirectory,
            LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES),
            databaseProvider
        )
    }

    val cacheDataSourceFactory: CacheDataSource.Factory by lazy {
        CacheDataSource.Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(
                DefaultHttpDataSource.Factory()
                    .setUserAgent("Nocturne")
                    .setConnectTimeoutMs(NetworkPolicy.HLS_CONNECT_TIMEOUT_MS)
                    .setReadTimeoutMs(NetworkPolicy.HLS_READ_TIMEOUT_MS)
                    .setAllowCrossProtocolRedirects(true)
            )
    }

    @Synchronized
    fun getCacheEntry(
        artist: String,
        album: String
    ): MotionArtworkHlsCacheEntry? {
        return readCacheEntries().firstOrNull {
            it.artist.equals(artist.trim(), ignoreCase = true) &&
                it.album.equals(album.trim(), ignoreCase = true)
        }
    }

    @Synchronized
    fun isCacheEntryAvailable(
        entry: MotionArtworkHlsCacheEntry
    ): Boolean {
        val cachedKeys = cache.keys

        return entry.playlistUrl in cachedKeys &&
            entry.variantUrl in cachedKeys
    }

    @Synchronized
    fun saveCacheEntry(entry: MotionArtworkHlsCacheEntry) {
        val entries = readCacheEntries().toMutableList()

        entries.removeAll {
            it.artist.equals(entry.artist, ignoreCase = true) &&
                it.album.equals(entry.album, ignoreCase = true)
        }

        entries.add(entry)
        writeCacheEntries(entries)
    }

    @Synchronized
    fun removeCacheEntry(
        artist: String,
        album: String
    ) {
        val entries = readCacheEntries().filterNot {
            it.artist.equals(artist.trim(), ignoreCase = true) &&
                it.album.equals(album.trim(), ignoreCase = true)
        }

        writeCacheEntries(entries)
    }

    private fun readCacheEntries(): List<MotionArtworkHlsCacheEntry> {
        if (!indexFile.exists()) return emptyList()

        return try {
            val json = JSONArray(indexFile.readText())

            buildList {
                for (index in 0 until json.length()) {
                    val item = json.optJSONObject(index) ?: continue

                    val artist = item.optString("artist")
                    val album = item.optString("album")
                    val playlistUrl = item.optString("playlistUrl")
                    val variantUrl = item.optString("variantUrl")

                    if (
                        artist.isBlank() ||
                        album.isBlank() ||
                        playlistUrl.isBlank() ||
                        variantUrl.isBlank()
                    ) continue

                    add(
                        MotionArtworkHlsCacheEntry(
                            artist = artist,
                            album = album,
                            playlistUrl = playlistUrl,
                            variantUrl = variantUrl,
                            variantIndex = item.optInt("variantIndex", -1),
                            downloadedAt = item.optLong("downloadedAt", 0L)
                        )
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeCacheEntries(
        entries: List<MotionArtworkHlsCacheEntry>
    ) {
        if (!artworkDirectory.exists()) {
            check(artworkDirectory.mkdirs()) {
                appContext.getString(R.string.hls_error_artwork_dir)
            }
        }

        val json = JSONArray()

        entries.forEach { entry ->
            json.put(
                JSONObject().apply {
                    put("artist", entry.artist)
                    put("album", entry.album)
                    put("playlistUrl", entry.playlistUrl)
                    put("variantUrl", entry.variantUrl)
                    put("variantIndex", entry.variantIndex)
                    put("downloadedAt", entry.downloadedAt)
                }
            )
        }

        val temporaryFile = File(
            artworkDirectory,
            "hls_cache_index.tmp"
        )

        temporaryFile.writeText(json.toString())

        if (indexFile.exists() && !indexFile.delete()) {
            throw IllegalStateException(
                appContext.getString(R.string.hls_error_index_update)
            )
        }

        if (!temporaryFile.renameTo(indexFile)) {
            throw IllegalStateException(
                appContext.getString(R.string.hls_error_index_save)
            )
        }
    }

    companion object {
        const val MAX_CACHE_BYTES = 500L * 1024 * 1024

        @Volatile
        private var INSTANCE: MotionArtworkHlsStorage? = null

        fun getInstance(context: Context): MotionArtworkHlsStorage {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: MotionArtworkHlsStorage(context)
                    .also { INSTANCE = it }
            }
        }
    }
}