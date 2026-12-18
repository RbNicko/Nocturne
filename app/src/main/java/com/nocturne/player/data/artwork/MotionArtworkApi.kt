package com.nocturne.player.data.artwork

import android.content.Context
import com.nocturne.player.data.HttpTextResult
import com.nocturne.player.data.NetworkPolicy
import com.nocturne.player.data.httpGetTextWithRetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale

class MotionArtworkApi(context: Context) {

    private val cacheDirectory = File(
        context.applicationContext.filesDir,
        "motion_artwork/api_cache"
    )

    sealed interface Result {
        data class Success(
            val response: MotionArtworkApiResponse,
            val fromCache: Boolean = false
        ) : Result

        data object NotFound : Result
        data object NetworkError : Result
    }

    suspend fun search(
        artist: String,
        album: String,
        title: String? = null
    ): Result = withContext(Dispatchers.IO) {

        val query = buildString {
            append("artist=${encode(artist)}")
            append("&album=${encode(album)}")

            if (!title.isNullOrBlank()) {
                append("&title=${encode(title)}")
            }
        }

        val cacheFile = File(
            cacheDirectory,
            "${cacheKey(artist, album, title)}.json"
        )

        val url = "https://artwork.m8tec.top/api/v1/artwork/search?$query"

        when (
            val result = httpGetTextWithRetry(
                url = url,
                headers = mapOf("Accept" to "application/json"),
                connectTimeoutMs = NetworkPolicy.HLS_CONNECT_TIMEOUT_MS,
                readTimeoutMs = NetworkPolicy.HLS_READ_TIMEOUT_MS
            )
        ) {
            is HttpTextResult.Success -> {
                val response = runCatching { parse(result.body) }.getOrNull()

                if (response == null) {
                    readCache(cacheFile)?.let {
                        return@withContext Result.Success(it, fromCache = true)
                    }
                    Result.NetworkError
                } else {
                    writeCache(cacheFile, result.body)
                    Result.Success(response)
                }
            }

            HttpTextResult.NotFound -> Result.NotFound

            is HttpTextResult.Failure -> {
                readCache(cacheFile)?.let {
                    Result.Success(it, fromCache = true)
                } ?: Result.NetworkError
            }
        }
    }

    private fun parse(body: String): MotionArtworkApiResponse? {
        val json = JSONObject(body)
        val url = json.optString("url").takeIf { it.isNotBlank() }
            ?: return null
        val artist = json.optString("artist").takeIf { it.isNotBlank() }
            ?: return null
        val album = json.optString("album").takeIf { it.isNotBlank() }
            ?: return null

        return MotionArtworkApiResponse(
            url = url,
            urlTall = json.optString("url_tall").takeIf { it.isNotBlank() },
            artist = artist,
            album = album,
            isCached = json.optBoolean("isCached", false)
        )
    }

    private fun readCache(file: File): MotionArtworkApiResponse? {
        if (!file.exists()) return null

        val age = System.currentTimeMillis() - file.lastModified()

        if (age > CACHE_MAX_AGE_MS) return null

        return runCatching {
            parse(file.readText())
        }.getOrNull()
    }

    private fun writeCache(file: File, body: String) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(body)
        }
    }

    private fun cacheKey(
        artist: String,
        album: String,
        title: String?
    ): String {
        val raw = listOf(
            artist.trim().lowercase(Locale.ROOT),
            album.trim().lowercase(Locale.ROOT),
            title.orEmpty().trim().lowercase(Locale.ROOT)
        ).joinToString("|")

        return Integer.toHexString(raw.hashCode())
    }

    private fun encode(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
    }

    private companion object {
        const val CACHE_MAX_AGE_MS = 30L * 24 * 60 * 60 * 1000
    }
}
