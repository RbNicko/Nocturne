package com.nocturne.player.data.artwork

import android.content.Context
import android.graphics.Movie
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.media.MediaMetadataRetriever
import android.os.Build
import com.nocturne.player.R
import java.io.File

data class MotionArtworkMetadata(
    val format: String,
    val duration: Long?,
    val width: Int,
    val height: Int,
    val fileSize: Long
)

class MotionArtworkValidator(private val context: Context) {

    fun validate(filePath: String): MotionArtworkMetadata {
        val file = File(filePath)

        require(file.isFile && file.length() > 0L) {
            context.getString(R.string.motion_error_file_missing)
        }

        return when {
            hasGifSignature(file) -> validateGif(file, context)
            hasVideoSignature(file) -> validateVideo(file, context)
            else -> throw IllegalArgumentException(
                context.getString(R.string.motion_error_format_invalid)
            )
        }
    }

    private fun hasGifSignature(file: File): Boolean {
        return file.inputStream().use { input ->
            val signature = ByteArray(6)
            if (input.read(signature) != 6) return@use false

            val header = signature.toString(Charsets.US_ASCII)
            header == "GIF87a" || header == "GIF89a"
        }
    }

private fun validateGif(file: File, context: Context): MotionArtworkMetadata {
    val width: Int
    val height: Int
    val duration: Long?

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(file)
        val drawable = ImageDecoder.decodeDrawable(source)

        width = drawable.intrinsicWidth
        height = drawable.intrinsicHeight

        require(drawable is AnimatedImageDrawable) {
            context.getString(R.string.motion_error_gif_no_animation)
        }

        duration = null
    } else {
        val movie = Movie.decodeFile(file.absolutePath)
            ?: throw IllegalArgumentException(
                context.getString(R.string.motion_error_gif_invalid)
            )

        width = movie.width()
        height = movie.height()
        duration = movie.duration().takeIf { it > 0 }?.toLong()

        require(duration != null) {
            context.getString(R.string.motion_error_gif_duration)
        }
    }

    require(width > 0 && height > 0) {
        context.getString(R.string.motion_error_gif_dimensions)
    }

    return MotionArtworkMetadata(
        format = "GIF",
        duration = duration,
        width = width,
        height = height,
        fileSize = file.length()
    )
}

private fun hasVideoSignature(file: File): Boolean {
    return file.inputStream().buffered().use { input ->
        val header = ByteArray(12)

        if (input.read(header) != header.size) {
            return@use false
        }

        val isMp4 =
            header[4] == 'f'.code.toByte() &&
            header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() &&
            header[7] == 'p'.code.toByte()

        val isWebM =
            header[0] == 0x1A.toByte() &&
            header[1] == 0x45.toByte() &&
            header[2] == 0xDF.toByte() &&
            header[3] == 0xA3.toByte()

        isMp4 || isWebM
    }
}

    private fun validateVideo(file: File, context: Context): MotionArtworkMetadata {
        val retriever = MediaMetadataRetriever()

        try {
            retriever.setDataSource(file.absolutePath)

            val width = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH
            )?.toIntOrNull() ?: 0

            val height = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT
            )?.toIntOrNull() ?: 0

            val duration = retriever.extractMetadata(
                MediaMetadataRetriever.METADATA_KEY_DURATION
            )?.toLongOrNull()

            require(width > 0 && height > 0) {
                context.getString(R.string.motion_error_video_no_track)
            }

            require(duration != null && duration > 0L) {
                context.getString(R.string.motion_error_video_duration)
            }

            val firstFrame = retriever.getFrameAtTime(
                0L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            )

            require(firstFrame != null) {
                context.getString(R.string.motion_error_video_frame)
            }

            firstFrame.recycle()

            return MotionArtworkMetadata(
                format = "VIDEO",
                duration = duration,
                width = width,
                height = height,
                fileSize = file.length()
            )
        } catch (error: Exception) {
            throw IllegalArgumentException(
                context.getString(R.string.motion_error_video_invalid),
                error
            )
        } finally {
            retriever.release()
        }
    }
}