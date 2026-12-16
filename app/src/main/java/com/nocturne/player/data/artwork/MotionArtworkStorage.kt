package com.nocturne.player.data.artwork

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.nocturne.player.R
import java.io.File
import java.io.IOException
import java.util.UUID

data class ImportedMotionArtwork(
    val filePath: String,
    val fileSize: Long,
    val originalName: String?
)

class MotionArtworkStorage(context: Context) {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    private val artworkDirectory = File(
        appContext.filesDir,
        "motion_artwork/imported"
    )

    fun importFile(uri: Uri, format: String): ImportedMotionArtwork {
        require(format == "GIF" || format == "VIDEO") {
            appContext.getString(R.string.motion_error_format_unsupported, format)
        }

        if (!artworkDirectory.exists() && !artworkDirectory.mkdirs()) {
            throw IOException(appContext.getString(R.string.motion_error_artwork_dir))
        }

        val originalName = getOriginalName(uri)
        val extension = getExtension(originalName, format)

        val destination = File(
            artworkDirectory,
            "${UUID.randomUUID()}.$extension"
        )

        try {
            val input = resolver.openInputStream(uri)
                ?: throw IOException(appContext.getString(R.string.motion_error_open_file))

            input.use { source ->
                destination.outputStream().use { output ->
                    source.copyTo(output)
                }
            }

            if (!destination.exists() || destination.length() == 0L) {
                throw IOException(appContext.getString(R.string.motion_error_file_empty))
            }

            return ImportedMotionArtwork(
                filePath = destination.absolutePath,
                fileSize = destination.length(),
                originalName = originalName
            )
        } catch (error: Exception) {
            destination.delete()
            throw error
        }
    }

    fun deleteFile(filePath: String): Boolean {
        val file = File(filePath)

        if (!file.exists()) return true

        val canonicalDirectory = artworkDirectory.canonicalFile
        val canonicalFile = file.canonicalFile

        require(
            canonicalFile.parentFile == canonicalDirectory
        ) {
            appContext.getString(R.string.motion_error_path)
        }

        return file.delete()
    }

    private fun getOriginalName(uri: Uri): String? {
        return resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(
                    cursor.getColumnIndexOrThrow(
                        OpenableColumns.DISPLAY_NAME
                    )
                )
            } else {
                null
            }
        }
    }

    private fun getExtension(name: String?, format: String): String {
        val extension = name
            ?.substringAfterLast('.', "")
            ?.lowercase()

        return when (format) {
            "GIF" -> "gif"

            "VIDEO" -> when (extension) {
                "webm" -> "webm"
                else -> "mp4"
            }

            else -> throw IllegalArgumentException(
                appContext.getString(R.string.motion_error_format_unsupported, format)
            )
        }
    }
}