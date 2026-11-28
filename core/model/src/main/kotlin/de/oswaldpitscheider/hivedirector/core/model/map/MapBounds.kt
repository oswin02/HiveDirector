package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint

data class BoundingBox(val south: Double, val west: Double, val north: Double, val east: Double)

/** AM-04: the area that holds all markers. */
object MapBounds {
    /** Half the size of the box around a single position, in degrees (about 500 m). */
    private const val MARGIN = 0.005

    fun fit(points: List<GeoPoint>): BoundingBox? {
        if (points.isEmpty()) return null
        val south = points.minOf { it.latitude }
        val north = points.maxOf { it.latitude }
        val west = points.minOf { it.longitude }
        val east = points.maxOf { it.longitude }
        return if (north - south < MARGIN && east - west < MARGIN) {
            BoundingBox(south - MARGIN, west - MARGIN, north + MARGIN, east + MARGIN)
        } else {
            BoundingBox(south, west, north, east)
        }
    }
}
