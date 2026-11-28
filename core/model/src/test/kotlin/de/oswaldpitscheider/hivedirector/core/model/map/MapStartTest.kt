package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MapStartTest {
    private val apiary = GeoPoint(46.7, 11.6)
    private val phone = GeoPoint(46.5, 11.3)

    @Test
    fun `AM-01 the map opens at the apiary's position`() {
        assertEquals(MapCamera(apiary, MapStart.NEAR_ZOOM), MapStart.of(apiary, phone))
    }

    @Test
    fun `AM-01 without it at the phone's last known position`() {
        assertEquals(MapCamera(phone, MapStart.NEAR_ZOOM), MapStart.of(null, phone))
    }

    @Test
    fun `AM-01 without both on South Tyrol`() {
        assertEquals(MapCamera(MapStart.SOUTH_TYROL, MapStart.REGION_ZOOM), MapStart.of(null, null))
    }
}
