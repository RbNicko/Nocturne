package com.nocturne.player.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class DatabaseMigrationTest {

    @Test
    fun migraDeVersion1AVersion8YConservaLosDatos() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "migration-test.db"
        context.deleteDatabase(databaseName)

        val path = context.getDatabasePath(databaseName)
        path.parentFile?.mkdirs()

        val legacy = SQLiteDatabase.openOrCreateDatabase(path, null)
        legacy.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `audio_tracks` (
                `id` INTEGER NOT NULL,
                `title` TEXT NOT NULL,
                `artist` TEXT NOT NULL,
                `album` TEXT NOT NULL,
                `duration` INTEGER NOT NULL,
                `uri` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        legacy.execSQL(
            """
            INSERT INTO `audio_tracks`
                (`id`, `title`, `artist`, `album`, `duration`, `uri`)
            VALUES
                (1, 'Canción de prueba', 'Artista', 'Álbum', 180000, 'content://audio/1')
            """.trimIndent()
        )
        legacy.version = 1
        legacy.close()

        val database = Room.databaseBuilder(
            context,
            MusicDatabase::class.java,
            databaseName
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
            .allowMainThreadQueries()
            .build()

        try {
            val sqlite = database.openHelper.readableDatabase

            sqlite.query(
                "SELECT title, artist, album, isrc FROM audio_tracks WHERE id = 1"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Canción de prueba", cursor.getString(0))
                assertEquals("Artista", cursor.getString(1))
                assertEquals("Álbum", cursor.getString(2))
                assertTrue(cursor.isNull(3))
            }

            val tables = mutableSetOf<String>()
            sqlite.query(
                "SELECT name FROM sqlite_master WHERE type = 'table'"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    tables.add(cursor.getString(0))
                }
            }

            assertTrue(
                tables.containsAll(
                    listOf(
                        "audio_tracks",
                        "favorites",
                        "play_stats",
                        "daily_play_stats",
                        "playback_events",
                        "album_motion_artwork"
                    )
                )
            )

            sqlite.query("PRAGMA user_version").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(8, cursor.getInt(0))
            }
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }
}
