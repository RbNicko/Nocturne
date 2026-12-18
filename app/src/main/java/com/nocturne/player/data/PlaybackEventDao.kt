package com.nocturne.player.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface PlaybackEventDao {
    @Insert
    suspend fun insert(event: PlaybackEventEntity)

    @Insert
    suspend fun insertAll(events: List<PlaybackEventEntity>)

    @Query("SELECT * FROM playback_events ORDER BY playedAt ASC")
    suspend fun getAllEvents(): List<PlaybackEventEntity>

    @Query("DELETE FROM playback_events")
    suspend fun deleteAll()

    @Query("""
        SELECT CAST(strftime('%H', playedAt / 1000, 'unixepoch', 'localtime') AS INTEGER) AS bucket,
               COUNT(*) AS playCount
        FROM playback_events
        WHERE playedAt >= :startMillis AND playedAt < :endMillis
        GROUP BY bucket
        ORDER BY bucket
    """)
    suspend fun getHourlyCounts(startMillis: Long, endMillis: Long): List<PlaybackBucketCount>

    @Query("""
        SELECT ((CAST(strftime('%w', playedAt / 1000, 'unixepoch', 'localtime') AS INTEGER) + 6) % 7) AS bucket,
               COUNT(*) AS playCount
        FROM playback_events
        WHERE playedAt >= :startMillis AND playedAt < :endMillis
        GROUP BY bucket
        ORDER BY bucket
    """)
    suspend fun getWeekdayCounts(startMillis: Long, endMillis: Long): List<PlaybackBucketCount>

    @Query("""
        SELECT ((CAST(strftime('%d', playedAt / 1000, 'unixepoch', 'localtime') AS INTEGER) - 1) / 7) AS bucket,
               COUNT(*) AS playCount
        FROM playback_events
        WHERE playedAt >= :startMillis AND playedAt < :endMillis
        GROUP BY bucket
        ORDER BY bucket
    """)
    suspend fun getWeekOfMonthCounts(startMillis: Long, endMillis: Long): List<PlaybackBucketCount>

    @Query("""
        SELECT (CAST(strftime('%m', playedAt / 1000, 'unixepoch', 'localtime') AS INTEGER) - 1) AS bucket,
               COUNT(*) AS playCount
        FROM playback_events
        WHERE playedAt >= :startMillis AND playedAt < :endMillis
        GROUP BY bucket
        ORDER BY bucket
    """)
    suspend fun getMonthCounts(startMillis: Long, endMillis: Long): List<PlaybackBucketCount>
}
