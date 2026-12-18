package com.nocturne.player.data

import kotlinx.coroutines.delay
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed interface HttpTextResult {
    data class Success(val body: String) : HttpTextResult
    data object NotFound : HttpTextResult
    data class Failure(val message: String? = null) : HttpTextResult
}

object NetworkPolicy {
    const val MAX_ATTEMPTS = 3
    const val CONNECT_TIMEOUT_MS = 8_000
    const val READ_TIMEOUT_MS = 8_000
    const val HLS_CONNECT_TIMEOUT_MS = 10_000
    const val HLS_READ_TIMEOUT_MS = 10_000
    const val INITIAL_BACKOFF_MS = 500L
    const val MAX_BACKOFF_MS = 2_000L
}

private sealed interface AttemptResult {
    data class Done(val result: HttpTextResult) : AttemptResult
    data class Retry(val message: String?) : AttemptResult
}

suspend fun httpGetTextWithRetry(
    url: String,
    userAgent: String = "Nocturne/1.0 (reproductor de música para Android)",
    headers: Map<String, String> = emptyMap(),
    maxAttempts: Int = NetworkPolicy.MAX_ATTEMPTS,
    connectTimeoutMs: Int = NetworkPolicy.CONNECT_TIMEOUT_MS,
    readTimeoutMs: Int = NetworkPolicy.READ_TIMEOUT_MS
): HttpTextResult {
    var backoffMs = NetworkPolicy.INITIAL_BACKOFF_MS
    var lastError: String? = null
    val attempts = maxAttempts.coerceAtLeast(1)

    for (attempt in 0 until attempts) {
        when (
            val outcome = httpGetTextOnce(
                url = url,
                userAgent = userAgent,
                headers = headers,
                connectTimeoutMs = connectTimeoutMs,
                readTimeoutMs = readTimeoutMs
            )
        ) {
            is AttemptResult.Done -> return outcome.result
            is AttemptResult.Retry -> {
                lastError = outcome.message
                if (attempt < attempts - 1) {
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(NetworkPolicy.MAX_BACKOFF_MS)
                }
            }
        }
    }

    return HttpTextResult.Failure(lastError)
}

private fun httpGetTextOnce(
    url: String,
    userAgent: String,
    headers: Map<String, String>,
    connectTimeoutMs: Int,
    readTimeoutMs: Int
): AttemptResult {
    val connection = try {
        URL(url).openConnection() as HttpURLConnection
    } catch (error: Exception) {
        return AttemptResult.Retry(error.message)
    }

    try {
        connection.requestMethod = "GET"
        connection.connectTimeout = connectTimeoutMs
        connection.readTimeout = readTimeoutMs
        connection.setRequestProperty("User-Agent", userAgent)
        headers.forEach { (name, value) ->
            connection.setRequestProperty(name, value)
        }

        return when (val code = connection.responseCode) {
            200 -> AttemptResult.Done(
                HttpTextResult.Success(
                    connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }
                )
            )

            404, 410 -> AttemptResult.Done(HttpTextResult.NotFound)

            408, 425, 429, in 500..599 ->
                AttemptResult.Retry("HTTP $code")

            in 400..499 ->
                AttemptResult.Done(HttpTextResult.Failure("HTTP $code"))

            else -> AttemptResult.Retry("HTTP $code")
        }
    } catch (error: IOException) {
        return AttemptResult.Retry(error.message)
    } catch (error: Exception) {
        return AttemptResult.Retry(error.message)
    } finally {
        connection.disconnect()
    }
}
