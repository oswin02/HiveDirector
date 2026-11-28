package de.oswaldpitscheider.hivedirector.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.PositionProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.GeoPoint
import de.oswaldpitscheider.hivedirector.core.model.map.Coordinates
import de.oswaldpitscheider.hivedirector.core.model.map.MapCamera
import de.oswaldpitscheider.hivedirector.core.model.map.MapStart
import de.oswaldpitscheider.hivedirector.core.model.map.PickedPosition
import de.oswaldpitscheider.hivedirector.core.model.map.TileState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PickPositionState(
    val styleJson: String,
    /** AM-01: where the map opens. */
    val camera: MapCamera,
    val marker: GeoPoint? = null,
    val frame: MapFrame = MapFrame(),
) {
    /** AM-02: the coordinates of the marker. */
    val markerText: String? get() = marker?.let { "${Coordinates.format(it.latitude)}, ${Coordinates.format(it.longitude)}" }
    val showSurface: Boolean get() = frame.showSurface
    val showNote: Boolean get() = frame.showNote
    val tiles: TileState get() = frame.tiles
}

/** AM-01, AM-02: placing an apiary by a tap. [start] is the apiary's position, if it has one. */
@HiltViewModel(assistedFactory = PickPositionViewModel.Factory::class)
class PickPositionViewModel @AssistedInject constructor(
    @Assisted start: GeoPoint?,
    positions: PositionProvider,
    private val session: MapSession,
    private val picked: PickedPosition,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(start: GeoPoint?): PickPositionViewModel
    }

    private val initial = PickPositionState(
        styleJson = session.styleJson,
        camera = MapStart.of(start, if (start == null) positions.lastKnown()?.let { GeoPoint(it.latitude, it.longitude) } else null),
        marker = start,
    )
    private val marker = MutableStateFlow(start)

    val state: StateFlow<PickPositionState> = combine(marker, session.open()) { point, frame -> initial.copy(marker = point, frame = frame) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, initial)

    init {
        // An old choice must not reach the edit that opens this map.
        picked.clear()
    }

    fun tap(point: GeoPoint) {
        marker.value = point
    }

    /** AM-02: hands the marker to the apiary edit. */
    fun use() {
        marker.value?.let(picked::pick)
    }

    fun noteRead() {
        viewModelScope.launch { session.noteRead() }
    }
}
