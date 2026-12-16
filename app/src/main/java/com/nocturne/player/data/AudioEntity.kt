package com.nocturne.player.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_tracks")
data class AudioEntity(

    @PrimaryKey
    val id: Long,

    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: String,

    val albumArtist: String? = null,
    val genre: String? = null,
    val year: Int? = null,
    val composer: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val isrc: String? = null,
    val audioFormat: String? = null,
    val audioQuality: String? = null,
    val isDolbyAtmos: Boolean? = null
)