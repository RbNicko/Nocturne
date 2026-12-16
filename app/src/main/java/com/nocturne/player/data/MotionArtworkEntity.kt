package com.nocturne.player.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "album_motion_artwork",
    indices = [
        Index(value = ["albumArtist", "albumTitle"])
    ]
)
data class MotionArtworkEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val albumArtist: String,
    val albumTitle: String,

    val format: String,

    val filePath: String,

    val fileSize: Long,

    val duration: Long? = null,

    val width: Int? = null,
    val height: Int? = null,

    val isPrimary: Boolean = false,

    val importedAt: Long = System.currentTimeMillis()
)