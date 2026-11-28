package de.oswaldpitscheider.hivedirector.core.model.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin

/** What the map draws at one place: a single marker or several merged into one (AM-05). */
sealed interface MarkerGroup<out M : MapMarker> {
    val center: GeoPoint
    val flagged: Boolean

    data class Single<out M : MapMarker>(val marker: M) : MarkerGroup<M> {
        override val center get() = marker.position
        override val flagged get() = marker.flagged
    }

    /** [expansionZoom] is the zoom at which the markers start to show apart. */
    data class Cluster<out M : MapMarker>(val markers: List<M>, override val center: GeoPoint, val expansionZoom: Double) : MarkerGroup<M> {
        override val flagged get() = markers.any { it.flagged }
    }
}

/** AM-05: markers closer than [DEFAULT_RADIUS] pixels merge into one. */
object MarkerClusters {
    const val MAX_ZOOM = 19.0
    const val DEFAULT_RADIUS = 48.0
    private const val TILE_SIZE = 256.0

    fun <M : MapMarker> cluster(markers: List<M>, zoom: Double, radius: Double = DEFAULT_RADIUS): List<MarkerGroup<M>> =
        groups(markers, zoom, radius).map { group ->
            if (group.size == 1) {
                MarkerGroup.Single(group.single())
            } else {
                val center = GeoPoint(group.sumOf { it.position.latitude } / group.size, group.sumOf { it.position.longitude } / group.size)
                MarkerGroup.Cluster(group, center, expansionZoom(group, zoom, radius))
            }
        }

    /** Greedy: each marker joins the first group whose first marker is within the radius. */
    private fun <M : MapMarker> groups(markers: List<M>, zoom: Double, radius: Double): List<List<M>> {
        val groups = mutableListOf<Pair<Pair<Double, Double>, MutableList<M>>>()
        for (marker in markers) {
            val (x, y) = pixels(marker.position, zoom)
            val group = groups.firstOrNull { (seed, _) -> hypot(seed.first - x, seed.second - y) <= radius }
            if (group != null) group.second += marker else groups += (x to y) to mutableListOf(marker)
        }
        return groups.map { it.second }
    }

    private fun <M : MapMarker> expansionZoom(group: List<M>, zoom: Double, radius: Double): Double {
        var next = zoom + 1
        while (next < MAX_ZOOM && groups(group, next, radius).size == 1) next += 1
        return next.coerceAtMost(MAX_ZOOM)
    }

    private fun pixels(point: GeoPoint, zoom: Double): Pair<Double, Double> {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val sine = sin(point.latitude * PI / 180).coerceIn(-0.9999, 0.9999)
        val x = (point.longitude + 180) / 360 * scale
        val y = (0.5 - ln((1 + sine) / (1 - sine)) / (4 * PI)) * scale
        return x to y
    }
}
