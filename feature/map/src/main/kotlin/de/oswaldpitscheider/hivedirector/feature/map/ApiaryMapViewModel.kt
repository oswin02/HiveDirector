package de.oswaldpitscheider.hivedirector.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.data.di.ComputationDispatcher
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Colony
import de.oswaldpitscheider.hivedirector.core.model.ColonyPlacement
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiarySummaries
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoLink
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.ApiaryMarker
import de.oswaldpitscheider.hivedirector.core.model.map.MapBounds
import de.oswaldpitscheider.hivedirector.core.model.map.MapCamera
import de.oswaldpitscheider.hivedirector.core.model.map.MapContent
import de.oswaldpitscheider.hivedirector.core.model.map.MapMarkers
import de.oswaldpitscheider.hivedirector.core.model.map.MapStart
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerClusters
import de.oswaldpitscheider.hivedirector.core.model.map.MarkerGroup
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.SettingsRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** AM-05: the text below a marker. */
internal fun ApiaryMarker.label() = "$name · $activeColonies"

/** A move of the map to a new camera; [id] makes each move a new one. */
data class CameraMove(val camera: MapCamera, val id: Int)

/** AM-06: the card of the tapped marker. */
data class SelectedApiary(val marker: ApiaryMarker, val navigateLink: String)

data class ApiaryMapState(
    val styleJson: String,
    val loading: Boolean = true,
    /** AM-04: the first view, which holds all markers. */
    val view: MapView = MapView.Camera(MapStart.of(null, null)),
    val groups: List<MarkerGroup<ApiaryMarker>> = emptyList(),
    /** AM-04: the names of the apiaries without a position. */
    val unplaced: List<String> = emptyList(),
    val selected: SelectedApiary? = null,
    val move: CameraMove? = null,
    val frame: MapFrame = MapFrame(),
)

/** AM-04 to AM-06: all apiaries on one map. */
@HiltViewModel
class ApiaryMapViewModel @Inject constructor(
    apiaries: ApiaryRepository,
    hives: HiveRepository,
    colonies: ColonyRepository,
    inspections: InspectionRepository,
    treatments: TreatmentRepository,
    tasks: TaskRepository,
    settings: SettingsRepository,
    private val session: MapSession,
    clock: Clock,
    zones: TimeZoneProvider,
    @param:ComputationDispatcher private val computation: CoroutineDispatcher,
) : ViewModel() {
    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    private val structure = combine(apiaries.observeAll(), hives.observeAll(), colonies.observeAll(), colonies.observeAllPlacements()) { a, h, c, p ->
        Structure(a, h, c, p)
    }

    private val content = combine(
        structure,
        inspections.observeLatestPerColony(),
        treatments.observeAll(),
        tasks.observeOpen(),
        settings.seasonIntervals,
    ) { s, inspectionList, treatmentList, taskList, seasons ->
        MapMarkers.of(ApiarySummaries.build(s.apiaries, s.hives, s.colonies, s.placements, inspectionList, treatmentList, taskList, seasons, today))
    }.flowOn(computation)

    private val interaction = MutableStateFlow(Interaction())

    val state: StateFlow<ApiaryMapState> = combine(content, interaction, session.open()) { map, ui, frame -> state(map, ui, frame) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ApiaryMapState(session.styleJson))

    private fun state(content: MapContent, ui: Interaction, frame: MapFrame): ApiaryMapState {
        val view = MapBounds.fit(content.markers.map { it.position })?.let { box -> MapView.Bounds(box, content.markers.map { it.label() }) } ?: MapView.Camera(MapStart.of(null, null))
        val selected = content.markers.firstOrNull { it.id == ui.selected }
        return ApiaryMapState(
            styleJson = session.styleJson,
            loading = false,
            view = view,
            groups = MarkerClusters.cluster(content.markers, ui.zoom),
            unplaced = content.unplaced.map { it.name },
            selected = selected?.let { SelectedApiary(it, GeoLink.of(it.position.latitude, it.position.longitude, it.name)) },
            move = ui.move,
            frame = frame,
        )
    }

    /** The map came to rest at [zoom]: the markers merge anew (AM-05). */
    fun zoomed(zoom: Double) {
        interaction.update { it.copy(zoom = zoom) }
    }

    /** AM-05, AM-06: merged markers open, a single one shows its card. */
    fun tapGroup(index: Int) {
        when (val group = state.value.groups.getOrNull(index)) {
            is MarkerGroup.Cluster -> interaction.update {
                it.copy(selected = null, move = CameraMove(MapCamera(group.center, group.expansionZoom), (it.move?.id ?: 0) + 1))
            }
            is MarkerGroup.Single -> interaction.update { it.copy(selected = group.marker.id) }
            null -> Unit
        }
    }

    @Suppress("UNUSED_PARAMETER") // The map reports where it was tapped; only that it was matters here.
    fun tapMap(point: GeoPoint) {
        interaction.update { it.copy(selected = null) }
    }

    fun noteRead() {
        viewModelScope.launch { session.noteRead() }
    }

    private data class Interaction(val zoom: Double = MapStart.REGION_ZOOM, val selected: UUID? = null, val move: CameraMove? = null)

    private data class Structure(
        val apiaries: List<Apiary>,
        val hives: List<Hive>,
        val colonies: List<Colony>,
        val placements: List<ColonyPlacement>,
    )
}
