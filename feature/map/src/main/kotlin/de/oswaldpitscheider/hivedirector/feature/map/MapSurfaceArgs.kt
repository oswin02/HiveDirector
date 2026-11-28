package de.oswaldpitscheider.hivedirector.feature.map

import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.BoundingBox
import de.oswaldpitscheider.hivedirector.core.model.map.MapCamera

/** Where a map starts: at a camera, or showing an area. */
sealed interface MapView {
    data class Camera(val camera: MapCamera) : MapView

    /** [labels] are the names drawn at the pins, which need room at the edges. */
    data class Bounds(val box: BoundingBox, val labels: List<String> = emptyList()) : MapView
}

/** One drawing on the map: a marker with its [label], or merged markers with their number ([cluster]). */
data class MapPin(val position: GeoPoint, val label: String, val flagged: Boolean = false, val cluster: Boolean = false)

/** What the map view shows and reports. A parameter of the screens, since the native map only runs on a device. */
data class MapSurfaceArgs(
    val styleJson: String,
    val view: MapView,
    val pins: List<MapPin> = emptyList(),
    val move: CameraMove? = null,
    /** AM-03: the sum of the taps on "+" (+1) and "−" (−1). */
    val zoomSteps: Int = 0,
    val onTap: (GeoPoint) -> Unit = {},
    /** The index in [pins] of a tapped pin. */
    val onPinTap: (Int) -> Unit = {},
    val onZoom: (Double) -> Unit = {},
)
