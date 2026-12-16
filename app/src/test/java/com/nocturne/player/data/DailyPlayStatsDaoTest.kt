package com.nocturne.player.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class DailyPlayStatsDaoTest {

    private lateinit var database: MusicDatabase
    private lateinit var dao: DailyPlayStatsDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            MusicDatabase::class.java
        ).allowMainThreadQueries().build()

        dao = database.dailyPlayStatsDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun topDelDiaOrdenaYLimitaA15() = runBlocking {
        for (id in 1L..20L) {
            dao.registerPlay(id, "2026-12-16")
        }
        repeat(3) {
            dao.registerPlay(20L, "2026-12-16")
        }

        val top = dao.getTopTracksForDay("2026-12-16")

        assertEquals(15, top.size)
        assertEquals(20L, top.first().trackId)
        assertEquals(4, top.first().playCount)
        assertEquals("2026-12-16", dao.getLatestRecordedDate("2026-12-31"))
    }

    @Test
    fun topEntreFechasSumaReproduccionesYDesempataPorId() = runBlocking {
        dao.registerPlay(5L, "2026-12-15")
        dao.registerPlay(5L, "2026-12-16")
        dao.registerPlay(3L, "2026-12-16")
        dao.registerPlay(3L, "2026-12-15")
        dao.registerPlay(9L, "2026-12-16")

        val top = dao.getTopTracksBetweenDates("2026-12-15", "2026-12-16")

        assertEquals(3, top.size)
        assertEquals(3L, top[0].trackId)
        assertEquals(2, top[0].playCount)
        assertEquals(5L, top[1].trackId)
        assertEquals(2, top[1].playCount)
        assertEquals(9L, top[2].trackId)
        assertEquals(1, top[2].playCount)
    }

    @Test
    fun topEntreFechasLimitaA15() = runBlocking {
        for (id in 1L..20L) {
            dao.registerPlay(id, "2026-12-10")
        }

        val top = dao.getTopTracksBetweenDates("2026-12-01", "2026-12-31")

        assertEquals(15, top.size)
    }
}
