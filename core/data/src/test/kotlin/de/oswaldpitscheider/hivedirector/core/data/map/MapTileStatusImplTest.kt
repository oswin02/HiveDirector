package de.oswaldpitscheider.hivedirector.core.data.map

import de.oswaldpitscheider.hivedirector.core.model.diagnostics.ErrorArea
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import de.oswaldpitscheider.hivedirector.core.testing.FakeErrorLog
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MapTileStatusImplTest {
    private val log = FakeErrorLog()
    private var online = true
    private val status = MapTileStatusImpl(log) { online }

    @Test
    fun `AM-10 a refusal makes the map unavailable and is logged once per opened map without the area`() {
        status.mapOpened()
        status.refused(429)
        status.refused(429)

        assertEquals(TileState.UNAVAILABLE, status.state.value)
        assertEquals(listOf(ErrorArea.MAP to "tiles unavailable: HTTP 429"), log.problems.toList())
    }

    @Test
    fun `AM-10 an error is logged without the address of the tile`() {
        status.mapOpened()
        status.failed(IOException("Failed to connect to https://tile.openstreetmap.org/15/17439/11590.png"))

        assertEquals(TileState.UNAVAILABLE, status.state.value)
        assertEquals(0, log.errors.size)
        val (area, text) = log.problems.single()
        assertEquals(ErrorArea.MAP, area)
        assertEquals("tiles unavailable: IOException", text)
        assertFalse(text.contains("17439"))
    }

    @Test
    fun `AM-10 a tile that arrives makes the map available again`() {
        status.mapOpened()
        status.refused(500)
        status.loaded()

        assertEquals(TileState.LOADED, status.state.value)
    }

    @Test
    fun `AM-10 opening a map starts afresh and logs again`() {
        status.mapOpened()
        status.refused(500)
        status.mapOpened()
        assertEquals(TileState.UNKNOWN, status.state.value)
        status.refused(500)

        assertEquals(2, log.problems.size)
    }

    @Test
    fun `AM-10 without a connection the map is unavailable at once`() {
        online = false

        status.mapOpened()

        assertEquals(TileState.UNAVAILABLE, status.state.value)
    }

    @Test
    fun `AM-10 a map opened without a connection is logged once, without the area`() {
        online = false

        status.mapOpened()
        status.failed(IOException("Failed to connect to https://tile.openstreetmap.org/15/17439/11590.png"))

        assertEquals(listOf(ErrorArea.MAP to "tiles unavailable: no connection"), log.problems.toList())

        status.mapOpened()

        assertEquals(2, log.problems.size)
    }
}
