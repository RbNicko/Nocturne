package com.nocturne.player.data.artwork

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MotionArtworkApi {

    suspend fun search(
        artist: String,
        album: String,
        title: String? = null
    ): MotionArtworkApiResponse? = withContext(Dispatchers.IO) {

        val query = buildString {
            append("artist=${encode(artist)}")
            append("&album=${encode(album)}")

            if (!title.isNullOrBlank()) {
                append("&title=${encode(title)}")
            }
        }

        val connection = URL(
            "https://artwork.m8tec.top/api/v1/artwork/search?$query"
        ).openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

            if (connection.responseCode !in 200..299) {
                return@withContext null
            }

            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val json = JSONObject(response)

            MotionArtworkApiResponse(
                url = json.getString("url"),
                urlTall = json.optString("url_tall")
                    .takeIf { it.isNotBlank() },
                artist = json.getString("artist"),
                album = json.getString("album"),
                isCached = json.optBoolean("isCached", false)
            )

        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String {
        return URLEncoder.encode(value, "UTF-8")
    }
}