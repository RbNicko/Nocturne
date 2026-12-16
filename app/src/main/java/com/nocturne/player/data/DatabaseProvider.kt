package com.nocturne.player.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """CREATE TABLE IF NOT EXISTS `playback_events` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `playedAt` INTEGER NOT NULL
            )""".trimIndent()
        )
        database.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_playback_events_playedAt` ON `playback_events` (`playedAt`)"
        )
    }
}

internal val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `album_motion_artwork` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `albumArtist` TEXT NOT NULL,
                `albumTitle` TEXT NOT NULL,
                `format` TEXT NOT NULL,
                `filePath` TEXT NOT NULL,
                `fileSize` INTEGER NOT NULL,
                `duration` INTEGER,
                `width` INTEGER,
                `height` INTEGER,
                `isPrimary` INTEGER NOT NULL,
                `importedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )

        database.execSQL(
            """
            CREATE INDEX IF NOT EXISTS
            `index_album_motion_artwork_albumArtist_albumTitle`
            ON `album_motion_artwork` (`albumArtist`, `albumTitle`)
            """.trimIndent()
        )
    }
}

object DatabaseProvider {

    @Volatile
    private var INSTANCE: MusicDatabase? = null

    fun getDatabase(context: Context): MusicDatabase {

        return INSTANCE ?: synchronized(this) {

            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                MusicDatabase::class.java,
                "nocturne_database"
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8
                )
                .build()
                .also { INSTANCE = it }
        }
    }
}
