package com.nocturne.player.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_6_7 = object : Migration(6, 7) {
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

object DatabaseProvider {

    @Volatile
    private var INSTANCE: MusicDatabase? = null

    fun getDatabase(context: Context): MusicDatabase {

        return INSTANCE ?: synchronized(this) {

            // Se vuelve a comprobar dentro del bloque: otro hilo pudo haber
            // creado la base de datos mientras este esperaba.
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
                    MIGRATION_6_7
                )
                .build()
                .also { INSTANCE = it }
        }
    }
}
