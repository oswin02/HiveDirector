package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// AM-13, AM-14 of docs/02-features/apiary-map.md.
class StationMapTest {
    private fun station(code: String, latitude: Double, longitude: Double) = WeatherStation(code, code, code, code, latitude, longitude)

    private val bozen = station("bozen", 46.50, 11.35)
    private val lana = station("lana", 46.60, 11.15)
    private val brixen = station("brixen", 46.72, 11.65)
    private val sterzing = station("sterzing", 46.89, 11.43)
    private val all = listOf(bozen, lana, brixen, sterzing)

    @Test
    fun `AM-13 every station of the list has a marker, the chosen ones flagged`() {
        val markers = StationMap.markers(all, listOf(ChosenStation("lana", "Lana")))

        assertEquals(all, markers.map { it.station })
        assertEquals(listOf("lana"), markers.filter { it.chosen && it.flagged }.map { it.station.code })
        assertEquals(GeoPoint(46.60, 11.15), markers[1].position)
    }

    @Test
    fun `AM-13 the map starts on the apiaries and the nearest station of each`() {
        val atBozen = GeoPoint(46.51, 11.34)
        val atBrixen = GeoPoint(46.71, 11.66)

        val area = StationMap.startArea(all, listOf(atBozen, atBrixen))

        assertEquals(setOf(atBozen, atBrixen, GeoPoint(46.50, 11.35), GeoPoint(46.72, 11.65)), area.toSet())
    }

    @Test
    fun `AM-13 a station nearest to two apiaries counts once`() {
        val area = StationMap.startArea(all, listOf(GeoPoint(46.51, 11.34), GeoPoint(46.49, 11.36)))

        assertEquals(3, area.size)
    }

    @Test
    fun `AM-13 without an apiary with coordinates the map shows all stations`() {
        assertEquals(all.map { GeoPoint(it.latitude, it.longitude) }, StationMap.startArea(all, emptyList()))
    }

    @Test
    fun `AM-13 without a list of stations the apiaries make the area`() {
        val apiary = GeoPoint(46.5, 11.3)

        assertEquals(listOf(apiary), StationMap.startArea(emptyList(), listOf(apiary)))
    }

    @Test
    fun `AM-14 stations close together merge, flagged when a chosen one is among them`() {
        val near = listOf(station("a", 46.7000, 11.6000), station("b", 46.7010, 11.6010), station("c", 46.2, 11.0))
        val markers = StationMap.markers(near, listOf(ChosenStation("b", "b")))

        val groups = MarkerClusters.cluster(markers, zoom = 9.0)

        val cluster = groups.filterIsInstance<MarkerGroup.Cluster<StationMarker>>().single()
        assertEquals(listOf("a", "b"), cluster.markers.map { it.station.code })
        assertTrue(cluster.flagged)
        assertEquals(3, MarkerClusters.cluster(markers, cluster.expansionZoom).size)
    }
}
