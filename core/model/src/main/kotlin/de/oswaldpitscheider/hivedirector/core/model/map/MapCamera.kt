package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint

/** What the map shows: its centre and zoom level (Web Mercator). */
data class MapCamera(val center: GeoPoint, val zoom: Double)

/** AM-01: where the map opens for placing an apiary. */
object MapStart {
    val SOUTH_TYROL = GeoPoint(46.65, 11.40)
    const val NEAR_ZOOM = 15.0
    const val REGION_ZOOM = 8.5

    fun of(apiary: GeoPoint?, lastKnown: GeoPoint?): MapCamera {
        val near = apiary ?: lastKnown
        return if (near != null) MapCamera(near, NEAR_ZOOM) else MapCamera(SOUTH_TYROL, REGION_ZOOM)
    }
}
