package de.oswaldpitscheider.hivedirector.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.GrowingDegreeSumResult
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.MapBounds
import de.oswaldpitscheider.hivedirector.core.model.map.MapCamera
import de.oswaldpitscheider.hivedirector.core.model.map.MapStart
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerClusters
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerGroup
import de.oswaldpitscheider.hivedirector.core.model.map.StationMap
import de.oswaldpitscheider.hivedirector.core.model.map.StationMarker
import de.oswaldpitscheider.hivedirector.core.model.map.position
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStation
import de.oswaldpitscheider.hivedirector.core.model.weather.ChosenStations
import de.oswaldpitscheider.hivedirector.core.model.weather.RemovedStation
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherCache
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherDownloader
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherSource
import de.oswaldpitscheider.hivedirector.core.model.weather.WeatherStations
import de.oswaldpitscheider.hivedirector.core.model.weather.name
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** An apiary shown for orientation (AM-14). */
data class ApiaryPlace(val name: String, val position: GeoPoint)

/** AM-15: the card of the tapped station. [sum] is null unless the device holds days of [year]. */
data class StationDetails(
    val code: String,
    val name: String,
    val kilometres: Int?,
    val year: Int,
    val sum: GrowingDegreeSumResult?,
    val chosen: Boolean,
    /** GD-08: false when 5 stations are chosen. */
    val canChoose: Boolean,
)

data class StationMapState(
    val styleJson: String,
    val loading: Boolean = true,
    val view: MapView = MapView.Camera(MapStart.of(null, null)),
    val groups: List<MarkerGroup<StationMarker>> = emptyList(),
    val apiaries: List<ApiaryPlace> = emptyList(),
    val selected: StationDetails? = null,
    val move: CameraMove? = null,
    val frame: MapFrame = MapFrame(),
)

/** AM-13 to AM-17: the weather stations on a map. It reads what the device holds and fetches nothing (AM-16). */
@HiltViewModel(assistedFactory = StationMapViewModel.Factory::class)
class StationMapViewModel @AssistedInject constructor(
    /** The language of the app ("de", "it", "en") for the names of the stations (AM-15). */
    @Assisted private val language: String,
    downloader: WeatherDownloader,
    apiaries: ApiaryRepository,
    private val settings: SettingsRepository,
    private val session: MapSession,
    clock: Clock,
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(language: String): StationMapViewModel
    }

    private val year = clock.now().atZone(WeatherSource.ZONE).year

    /** Only the cache is read, never the source (AM-16, GD-09). */
    private val cache = flow { emit(downloader.cache()) }
    private val places = apiaries.observeAll().map { list ->
        list.mapNotNull { apiary -> apiary.position?.let { ApiaryPlace(apiary.name, it) } }
    }
    private val interaction = MutableStateFlow(Interaction())
    private var lastRemoved: RemovedStation? = null

    val state: StateFlow<StationMapState> = combine(cache, places, settings.chosenWeatherStations, interaction, session.open()) { held, places, chosen, ui, frame ->
        build(held, places, chosen, ui, frame)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StationMapState(session.styleJson))

    private fun build(held: WeatherCache, places: List<ApiaryPlace>, chosen: List<ChosenStation>, ui: Interaction, frame: MapFrame): StationMapState {
        val positions = places.map { it.position }
        val markers = StationMap.markers(held.stations, chosen)
        val view = MapBounds.fit(StationMap.startArea(held.stations, positions))?.let { box -> MapView.Bounds(box, places.map { it.name }) }
            ?: MapView.Camera(MapStart.of(null, null))
        val selected = markers.firstOrNull { it.station.code == ui.selected }?.let { marker ->
            val code = marker.station.code
            StationDetails(
                code = code,
                name = marker.station.name(language),
                kilometres = WeatherStations.kilometresToNearest(marker.station, positions),
                year = year,
                sum = held.heldSum(code, year),
                chosen = marker.chosen,
                canChoose = chosen.size < ChosenStation.MAX,
            )
        }
        return StationMapState(
            styleJson = session.styleJson,
            loading = false,
            view = view,
            groups = MarkerClusters.cluster(markers, ui.zoom),
            apiaries = places,
            selected = selected,
            move = ui.move,
            frame = frame,
        )
    }

    /** The map came to rest at [zoom]: the stations merge anew (AM-14). */
    fun zoomed(zoom: Double) {
        interaction.update { it.copy(zoom = zoom) }
    }

    /** AM-14, AM-15: merged stations open, a single one shows its card. */
    fun tapGroup(index: Int) {
        when (val group = state.value.groups.getOrNull(index)) {
            is MarkerGroup.Cluster -> interaction.update {
                it.copy(selected = null, move = CameraMove(MapCamera(group.center, group.expansionZoom), (it.move?.id ?: 0) + 1))
            }
            is MarkerGroup.Single -> interaction.update { it.copy(selected = group.marker.station.code) }
            null -> Unit
        }
    }

    @Suppress("UNUSED_PARAMETER") // The map reports where it was tapped; only that it was matters here.
    fun tapMap(point: GeoPoint) {
        interaction.update { it.copy(selected = null) }
    }

    /** AM-15, GD-08: the station is chosen with its name as shown. */
    fun choose(code: String) {
        viewModelScope.launch {
            val station = cache.first().stations.firstOrNull { it.code == code } ?: return@launch
            ChosenStations.add(settings.chosenWeatherStations.first(), ChosenStation(code, station.name(language)))
                ?.let { settings.setChosenWeatherStations(it) }
        }
    }

    /** AM-15, GD-08. */
    fun remove(code: String) {
        viewModelScope.launch {
            val removal = ChosenStations.remove(settings.chosenWeatherStations.first(), code) ?: return@launch
            lastRemoved = removal.removed
            settings.setChosenWeatherStations(removal.chosen)
        }
    }

    /** GD-08: "Undo" puts the station removed last back at its place; a second call does nothing. */
    fun undoRemove() {
        val removed = lastRemoved ?: return
        lastRemoved = null
        viewModelScope.launch {
            ChosenStations.restore(settings.chosenWeatherStations.first(), removed)?.let { settings.setChosenWeatherStations(it) }
        }
    }

    fun noteRead() {
        viewModelScope.launch { session.noteRead() }
    }

    private data class Interaction(val zoom: Double = MapStart.REGION_ZOOM, val selected: String? = null, val move: CameraMove? = null)
}
