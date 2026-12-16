package com.nocturne.player.data

import android.content.ContentUris
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.nocturne.player.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext


suspend fun loadAudioTracks(
    context: Context,
    excludedFolders: Set<String> = emptySet()
): List<AudioTrack> = withContext(Dispatchers.IO) {

    val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

    val usesRelativePath = Build.VERSION.SDK_INT >= 29

    val pathColumnName = if (usesRelativePath) {
        MediaStore.MediaColumns.RELATIVE_PATH
    } else {
        MediaStore.MediaColumns.DATA
    }

    val storageRoot = Environment.getExternalStorageDirectory().absolutePath + "/"

    val projection = arrayOf(
        MediaStore.Audio.Media._ID,
        MediaStore.Audio.Media.TITLE,
        MediaStore.Audio.Media.ARTIST,
        MediaStore.Audio.Media.ALBUM,
        MediaStore.Audio.Media.DURATION,
        MediaStore.Audio.Media.ALBUM_ARTIST,
        MediaStore.Audio.Media.YEAR,
        MediaStore.Audio.Media.COMPOSER,
        MediaStore.Audio.Media.TRACK,
        MediaStore.MediaColumns.MIME_TYPE,
        pathColumnName
    )

    val sortOrder =
        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

    val tracks = mutableListOf<AudioTrack>()

    context.contentResolver.query(
        collection,
        projection,
        null,
        null,
        sortOrder
    )?.use { cursor ->

        val idColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media._ID
        )

        val titleColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.TITLE
        )

        val artistColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.ARTIST
        )

        val albumColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.ALBUM
        )

        val durationColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.DURATION
        )

        val albumArtistColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.ALBUM_ARTIST
        )

        val yearColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.YEAR
        )

        val composerColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.COMPOSER
        )

        val trackColumn = cursor.getColumnIndexOrThrow(
            MediaStore.Audio.Media.TRACK
        )

        val mimeTypeColumn = cursor.getColumnIndexOrThrow(
            MediaStore.MediaColumns.MIME_TYPE
        )

        val pathColumn = cursor.getColumnIndexOrThrow(pathColumnName)

        while (cursor.moveToNext()) {

            val rawPath = cursor.getString(pathColumn).orEmpty()

            val relativePath = if (usesRelativePath) {
                rawPath
            } else {
                rawPath
                    .removePrefix(storageRoot)
                    .substringBeforeLast('/', "") + "/"
            }

            if (excludedFolders.any {
                    relativePath.startsWith(it, ignoreCase = true)
                }
            ) {
                continue
            }

            val id = cursor.getLong(idColumn)

            val title = cursor.getString(titleColumn)
                ?: context.getString(R.string.unknown_title)

            val artist = cursor.getString(artistColumn)
                ?: context.getString(R.string.unknown_artist)

            val album = cursor.getString(albumColumn)
                ?: context.getString(R.string.unknown_album)

            val duration = cursor.getLong(durationColumn)

            val mimeType = cursor.getString(mimeTypeColumn)
            ?.lowercase()

            val audioFormat = when (mimeType) {
                "audio/flac", "audio/x-flac" -> "FLAC"
                "audio/eac3", "audio/x-eac3" -> "E-AC-3"
                "audio/aac" -> "AAC"
                "audio/mpeg" -> "MP3"
                "audio/ogg" -> "OGG"
                "audio/wav", "audio/x-wav" -> "WAV"
                "audio/alac" -> "ALAC"
                "audio/mp4", "audio/x-m4a" -> "M4A"
                else -> mimeType?.substringAfter("/")?.uppercase()
            }

            val audioQuality = when (audioFormat) {
                "FLAC", "ALAC" -> "Lossless"
                else -> null
            }

            val albumArtist = cursor.getString(albumArtistColumn)
                ?.takeIf { it.isNotBlank() }

            val year = cursor.getInt(yearColumn)
                .takeIf { it > 0 }

            val composer = cursor.getString(composerColumn)
                ?.takeIf { it.isNotBlank() }

            val trackValue = cursor.getInt(trackColumn)

            val trackNumber = (trackValue and 0xFFFF)
                .takeIf { it > 0 }

            val discNumber = (trackValue ushr 16)
                .takeIf { it > 0 }

            val contentUri = ContentUris.withAppendedId(
                collection,
                id
            )

           val embeddedMetadata = runCatching {
               val retriever = android.media.MediaMetadataRetriever()
               try {
                   retriever.setDataSource(context, contentUri)
                   val genre = retriever
                       .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_GENRE)
                       ?.trim()
                       ?.takeIf { it.isNotEmpty() }
                   val embeddedYear = retriever
                       .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_YEAR)
                       ?.trim()
                       ?.substringBefore('-')
                       ?.toIntOrNull()
                       ?.takeIf { it > 0 }
                       ?: retriever
                           .extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DATE)
                           ?.trim()
                           ?.take(4)
                           ?.toIntOrNull()
                           ?.takeIf { it > 0 }
                   genre to embeddedYear
               } finally {
                   retriever.release()
               }
           }.getOrNull()

            tracks.add(
                AudioTrack(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    duration = duration,
                    uri = contentUri,
                    albumArtist = albumArtist,
                   genre = embeddedMetadata?.first,
                   year = year ?: embeddedMetadata?.second,
                    composer = composer,
                    trackNumber = trackNumber,
                    discNumber = discNumber,
                    audioFormat = audioFormat,
                    audioQuality = audioQuality
                )
            )
        }
    }

    tracks
}
