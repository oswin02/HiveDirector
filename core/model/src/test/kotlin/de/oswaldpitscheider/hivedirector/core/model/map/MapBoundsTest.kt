package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MapBoundsTest {
    @Test
    fun `AM-04 the first view holds all markers`() {
        val box = MapBounds.fit(listOf(GeoPoint(46.2, 11.8), GeoPoint(46.7, 11.0)))

        assertEquals(BoundingBox(south = 46.2, west = 11.0, north = 46.7, east = 11.8), box)
    }

    @Test
    fun `AM-04 one marker gets a box around it, none gets none`() {
        val box = MapBounds.fit(listOf(GeoPoint(46.2, 11.8)))!!

        assertTrue(box.south < 46.2 && box.north > 46.2 && box.west < 11.8 && box.east > 11.8)
        assertNull(MapBounds.fit(emptyList()))
    }
}
