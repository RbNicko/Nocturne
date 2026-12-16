package com.nocturne.player.data.artwork

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.nocturne.player.R
import com.nocturne.player.data.MotionArtworkEntity
import com.nocturne.player.data.MusicDatabase
import java.io.File

class MotionArtworkRepository(
    context: Context,
    private val database: MusicDatabase
) {

    private val appContext = context.applicationContext
    private val storage = MotionArtworkStorage(context)
    private val validator = MotionArtworkValidator(context)
    private val dao = database.motionArtworkDao()

    suspend fun importArtwork(
        uri: Uri,
        artist: String,
        album: String,
        format: String,
        makePrimary: Boolean = false
    ): MotionArtworkEntity {

        require(artist.isNotBlank()) {
            appContext.getString(R.string.motion_error_artist_empty)
        }

        require(album.isNotBlank()) {
            appContext.getString(R.string.motion_error_album_empty)
        }

        val normalizedFormat = format.uppercase()

        require(normalizedFormat == "GIF" || normalizedFormat == "VIDEO") {
            appContext.getString(R.string.motion_error_format_unsupported_short)
        }

        val imported = storage.importFile(uri, normalizedFormat)

        try {
            val metadata = validator.validate(imported.filePath)

            require(metadata.format == normalizedFormat) {
                appContext.getString(R.string.motion_error_format_mismatch)
            }

            return database.withTransaction {
                val existing = dao.getForAlbum(artist, album)

                val shouldBePrimary =
                    makePrimary || existing.none { it.isPrimary }

                if (shouldBePrimary) {
                    dao.clearPrimaryForAlbum(artist, album)
                }

                val artwork = MotionArtworkEntity(
                    albumArtist = artist,
                    albumTitle = album,
                    format = metadata.format,
                    filePath = imported.filePath,
                    fileSize = metadata.fileSize,
                    duration = metadata.duration,
                    width = metadata.width,
                    height = metadata.height,
                    isPrimary = shouldBePrimary
                )

                val id = dao.insert(artwork)

                artwork.copy(id = id)
            }
        } catch (error: Exception) {
            storage.deleteFile(imported.filePath)
            throw error
        }
    }

    suspend fun getForAlbum(
        artist: String,
        album: String
    ): List<MotionArtworkEntity> {
        return dao.getForAlbum(artist, album)
    }


    suspend fun getRandomArtwork(
        artist: String,
        album: String
    ): MotionArtworkEntity? {

        return dao.getForAlbum(artist, album)
            .filter { artwork ->
                val file = File(artwork.filePath)
                file.isFile && file.length() > 0L
            }
            .randomOrNull()
    }

    suspend fun setPrimary(id: Long): Boolean {
        return database.withTransaction {
            val artwork = dao.getById(id) ?: return@withTransaction false

            dao.clearPrimaryForAlbum(
                artwork.albumArtist,
                artwork.albumTitle
            )

            dao.setPrimary(id)
            true
        }
    }

    suspend fun deleteArtwork(id: Long): Boolean {
        val artwork = dao.getById(id) ?: return false

        val fileDeleted = storage.deleteFile(artwork.filePath)

        if (!fileDeleted) {
            return false
        }

        database.withTransaction {
            dao.delete(artwork)
        }

        return true
    }
}