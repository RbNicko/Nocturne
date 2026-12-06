package com.nocturne.player.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "playback_events",
    indices = [Index(value = ["playedAt"])]
)
data class PlaybackEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playedAt: Long
)

data class PlaybackBucketCount(
    val bucket: Int,
    val playCount: Int
)
