package com.nocturne.player.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface MotionArtworkDao {

    @Query("""
        SELECT * FROM album_motion_artwork
        WHERE albumArtist = :artist
        AND albumTitle = :album
        ORDER BY isPrimary DESC, importedAt ASC
    """)
    suspend fun getForAlbum(
        artist: String,
        album: String
    ): List<MotionArtworkEntity>

    @Query("""
        SELECT * FROM album_motion_artwork
        WHERE id = :id
        LIMIT 1
    """)
    suspend fun getById(id: Long): MotionArtworkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(artwork: MotionArtworkEntity): Long

    @Update
    suspend fun update(artwork: MotionArtworkEntity)

    @Delete
    suspend fun delete(artwork: MotionArtworkEntity)

    @Query("""
        DELETE FROM album_motion_artwork
        WHERE albumArtist = :artist
        AND albumTitle = :album
    """)
    suspend fun deleteForAlbum(
        artist: String,
        album: String
    )

    @Query("""
        UPDATE album_motion_artwork
        SET isPrimary = 0
        WHERE albumArtist = :artist
        AND albumTitle = :album
    """)
    suspend fun clearPrimaryForAlbum(
        artist: String,
        album: String
    )

    @Query("""
        UPDATE album_motion_artwork
        SET isPrimary = 1
        WHERE id = :id
    """)
    suspend fun setPrimary(id: Long)
}