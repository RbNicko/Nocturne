package com.nocturne.player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsFileParserTest {

    @Test
    fun parseaDocumentoConPalabrasSincronizadas() {
        val yaml = """
            version: "1.0"
            metadata:
              title: "Canción"
              artist: "Artista"
              album: "Álbum"
              duration_ms: 123000
            lines:
              - text: "Hola mundo"
                start_ms: 1000
                end_ms: 3000
                words:
                  - text: "Hola"
                    start_ms: 1000
                    end_ms: 2000
                  - text: "mundo"
                    start_ms: 2000
                    end_ms: 3000
              - text: "Otra línea"
                start_ms: 4000
        """.trimIndent()

        val document = LyricsFileParser.parse(yaml)

        assertNotNull(document)
        document!!
        assertEquals("Canción", document.metadata.title)
        assertEquals("Artista", document.metadata.artist)
        assertEquals("Álbum", document.metadata.album)
        assertEquals(123000L, document.metadata.durationMs)
        assertEquals(2, document.lyrics.synced.size)
        assertEquals(2, document.lyrics.synced[0].segments.size)
        assertEquals("Hola mundo\nOtra línea", document.lyrics.plain)
        assertEquals(LyricsSyncLevel.WORD, document.lyrics.syncLevel)
        assertEquals(LyricsSourceFormat.LYRICSFILE, document.lyrics.sourceFormat)
        assertTrue(document.lyrics.isSynced)
    }

    @Test
    fun usaTextoPlanoCuandoNoHayLineas() {
        val yaml = """
            version: "1.0"
            metadata:
              title: "Canción"
              artist: "Artista"
            plain: "Letra plana"
        """.trimIndent()

        val document = LyricsFileParser.parse(yaml)

        assertNotNull(document)
        assertEquals("Letra plana", document!!.lyrics.plain)
        assertEquals(LyricsSyncLevel.NONE, document.lyrics.syncLevel)
        assertEquals(0, document.lyrics.synced.size)
    }

    @Test
    fun aceptaDocumentoInstrumental() {
        val yaml = """
            version: "1.0"
            metadata:
              title: "Interludio"
              artist: "Artista"
              instrumental: true
        """.trimIndent()

        val document = LyricsFileParser.parse(yaml)

        assertNotNull(document)
        assertEquals("♪ Instrumental ♪", document!!.lyrics.plain)
        assertEquals(LyricsSyncLevel.NONE, document.lyrics.syncLevel)
    }

    @Test
    fun rechazaVersionNoCompatible() {
        val yaml = """
            version: "2.0"
            metadata:
              title: "Canción"
              artist: "Artista"
            plain: "Letra"
        """.trimIndent()

        assertNull(LyricsFileParser.parse(yaml))
    }

    @Test
    fun rechazaLineaConFinAnteriorAlInicio() {
        val yaml = """
            version: "1.0"
            metadata:
              title: "Canción"
              artist: "Artista"
            lines:
              - text: "Hola"
                start_ms: 3000
                end_ms: 1000
        """.trimIndent()

        assertNull(LyricsFileParser.parse(yaml))
    }

    @Test
    fun rechazaDocumentoVacio() {
        assertNull(LyricsFileParser.parse("   "))
    }
}
