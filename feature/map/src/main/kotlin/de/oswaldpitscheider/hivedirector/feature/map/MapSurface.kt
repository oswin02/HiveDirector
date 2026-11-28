package de.oswaldpitscheider.hivedirector.feature.map

import android.graphics.PointF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.android.maps.MapView as LibreView

private const val PINS = "pins"
private const val ICON = "icon"
private const val INDEX = "index"

/**
 * The MapLibre view (AM-01 to AM-06). It needs the native library, so it runs on a device only; MapEngine has started
 * MapLibre before it is composed. The library's own attribution and logo are replaced by [MapAttribution] (AM-07).
 */
@Composable
internal fun MapLibreSurface(args: MapSurfaceArgs, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(args)
    val view = remember { LibreView(context).apply { onCreate(null) } }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var appliedSteps by remember { mutableIntStateOf(args.zoomSteps) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, view) {
        var started = false
        var resumed = false
        // A new observer receives the events up to the current state, so the view catches up.
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> { view.onStart(); started = true }
                Lifecycle.Event.ON_RESUME -> { view.onResume(); resumed = true }
                Lifecycle.Event.ON_PAUSE -> { view.onPause(); resumed = false }
                Lifecycle.Event.ON_STOP -> { view.onStop(); started = false }
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (resumed) view.onPause()
            if (started) view.onStop()
            view.onDestroy()
        }
    }

    LaunchedEffect(view) {
        view.getMapAsync { libre ->
            libre.uiSettings.isAttributionEnabled = false
            libre.uiSettings.isLogoEnabled = false
            libre.uiSettings.isTiltGesturesEnabled = false
            // AM-03: turned only by two fingers; the north arrow turns it back.
            libre.uiSettings.isCompassEnabled = true
            // AM-08: no tiles of other zoom levels in advance.
            libre.setPrefetchZoomDelta(0)
            libre.addOnMapClickListener { tapped ->
                val screen: PointF = libre.projection.toScreenLocation(tapped)
                val hits = libre.queryRenderedFeatures(screen, PINS).mapNotNull { it.getNumberProperty(INDEX)?.toInt() }
                val pin = tappedPin(hits, current.pins)
                if (pin != null) current.onPinTap(pin) else current.onTap(GeoPoint(tapped.latitude, tapped.longitude))
                true
            }
            libre.addOnCameraIdleListener { current.onZoom(libre.cameraPosition.zoom) }
            libre.setStyle(Style.Builder().fromJson(current.styleJson)) { loaded ->
                loaded.addSource(GeoJsonSource(PINS))
                loaded.addLayer(
                    SymbolLayer(PINS, PINS).withProperties(
                        PropertyFactory.iconImage(Expression.get(ICON)),
                        PropertyFactory.iconAllowOverlap(true),
                        PropertyFactory.iconIgnorePlacement(true),
                        // AM-14: drawn in the order of the pins, so the stations lie above the apiaries; by default the
                        // library orders them from north to south.
                        PropertyFactory.symbolZOrder(Property.SYMBOL_Z_ORDER_SOURCE),
                    ),
                )
                style = loaded
            }
            // The view is laid out by now, so an area can be fitted.
            view.post {
                when (val start = current.view) {
                    is MapView.Camera -> libre.cameraPosition = CameraPosition.Builder()
                        .target(start.camera.center.toLatLng())
                        .zoom(start.camera.zoom)
                        .build()
                    is MapView.Bounds -> {
                        val padding = PinImages.fitPadding(start.labels, density, view.width)
                        libre.moveCamera(
                            CameraUpdateFactory.newLatLngBounds(
                                LatLngBounds.Builder()
                                    .include(LatLng(start.box.south, start.box.west))
                                    .include(LatLng(start.box.north, start.box.east))
                                    .build(),
                                padding.horizontal,
                                padding.vertical,
                                padding.horizontal,
                                padding.vertical,
                            ),
                        )
                    }
                }
                map = libre
            }
        }
    }

    LaunchedEffect(style, args.pins) {
        val loaded = style ?: return@LaunchedEffect
        // The style has no fonts of a server, so each pin is drawn as a picture with its text.
        val features = args.pins.mapIndexed { index, pin ->
            val icon = "pin-${pin.hashCode()}"
            loaded.addImage(icon, PinImages.draw(pin, density))
            Feature.fromGeometry(Point.fromLngLat(pin.position.longitude, pin.position.latitude)).apply {
                addStringProperty(ICON, icon)
                addNumberProperty(INDEX, index)
            }
        }
        loaded.getSourceAs<GeoJsonSource>(PINS)?.setGeoJson(FeatureCollection.fromFeatures(features))
    }

    LaunchedEffect(map, args.move) {
        val move = args.move ?: return@LaunchedEffect
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(move.camera.center.toLatLng(), move.camera.zoom))
    }

    LaunchedEffect(map, args.zoomSteps) {
        val ready = map ?: return@LaunchedEffect
        val steps = args.zoomSteps - appliedSteps
        if (steps != 0) ready.animateCamera(CameraUpdateFactory.zoomBy(steps.toDouble()))
        appliedSteps = args.zoomSteps
    }

    AndroidView(factory = { view }, modifier = modifier)
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)
