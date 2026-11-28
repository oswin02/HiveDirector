package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStations
import de.oswaldpitscheider.hivedirector.core.model.weather.position

/** One weather station on its map (AM-13, AM-14). */
data class StationMarker(val station: WeatherStation, val chosen: Boolean) : MapMarker {
    override val position: GeoPoint get() = station.position

    /** AM-14: a chosen station carries a sign. */
    override val flagged: Boolean get() = chosen
}

object StationMap {
    /** AM-13: a marker for every station of the list. */
    fun markers(stations: List<WeatherStation>, chosen: List<ChosenStation>): List<StationMarker> {
        val codes = chosen.mapTo(mutableSetOf()) { it.code }
        return stations.map { StationMarker(it, it.code in codes) }
    }

    /**
     * AM-13: what the first view holds: the [apiaries] and the nearest station of each (GD-07), without an apiary all
     * stations.
     */
    fun startArea(stations: List<WeatherStation>, apiaries: List<GeoPoint>): List<GeoPoint> {
        if (apiaries.isEmpty()) return stations.map { it.position }
        val nearest = apiaries.mapNotNull { WeatherStations.nearest(stations, it.latitude, it.longitude).firstOrNull()?.station }
        return apiaries + nearest.distinct().map { it.position }
    }
}
