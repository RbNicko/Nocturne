package com.nocturne.player.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LrcParserTest {

    @Test
    fun parseaTimestampsDeLinea() {
        val lines = LrcParser.parse(
            "[00:01.50]Hola\n[00:03.250]Mundo"
        )

        assertEquals(2, lines.size)
        assertEquals(1500L, lines[0].timeMs)
        assertEquals("Hola", lines[0].text)
        assertEquals(3250L, lines[1].timeMs)
        assertEquals("Mundo", lines[1].text)
    }

    @Test
    fun expandeVariosTimestampsEnUnaLinea() {
        val lines = LrcParser.parse("[00:01.00][00:05.00]Estribillo")

        assertEquals(2, lines.size)
        assertEquals(1000L, lines[0].timeMs)
        assertEquals(5000L, lines[1].timeMs)
        assertEquals("Estribillo", lines[0].text)
        assertEquals("Estribillo", lines[1].text)
    }

    @Test
    fun parseaPalabrasConTimestampInline() {
        val lines = LrcParser.parse(
            "[00:01.00]<00:01.00>Hola <00:01.50>mundo"
        )

        assertEquals(1, lines.size)
        val line = lines[0]
        assertEquals("Hola mundo", line.text)
        assertEquals(2, line.segments.size)
        assertEquals(LyricSegmentType.WORD, line.segments[0].type)
        assertEquals(1000L, line.segments[0].startMs)
        assertEquals(1500L, line.segments[0].endMs)
        assertEquals(1500L, line.segments[1].startMs)
    }

    @Test
    fun extraeVozDeLaLinea() {
        val lines = LrcParser.parse("[00:01.00]<v2>Hola")

        assertEquals(1, lines.size)
        assertEquals("v2", lines[0].voiceId)
        assertEquals("Hola", lines[0].text)
    }

    @Test
    fun parseaLineaDeFondo() {
        val lines = LrcParser.parse(
            "[bg:<00:10.00>Coros <00:12.00>final]"
        )

        assertEquals(1, lines.size)
        assertEquals("bcv", lines[0].voiceId)
        assertEquals(10000L, lines[0].timeMs)
        assertEquals(12000L, lines[0].endTimeMs)
        assertEquals("Coros final", lines[0].text)
    }

    @Test
    fun detectaSincronizacionSoloConDosLineas() {
        assertTrue(LrcParser.looksSynced("[00:01.00]A\n[00:02.00]B"))
        assertFalse(LrcParser.looksSynced("[00:01.00]A solo"))
        assertFalse(LrcParser.looksSynced("Texto plano"))
    }

    @Test
    fun quitaTimestampsYEtiquetasDeVoz() {
        val plain = LrcParser.stripTimestamps(
            "[00:01.00]Hola\n[00:02.00]<v1>Mundo"
        )

        assertEquals("Hola\nMundo", plain)
    }
}
