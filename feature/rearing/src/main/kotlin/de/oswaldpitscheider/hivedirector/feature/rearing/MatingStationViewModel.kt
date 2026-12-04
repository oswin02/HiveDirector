package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

data class MatingStationState(
    val loading: Boolean = true,
    val station: MatingStation? = null,
    /** RS-25: the last day of the season is past. */
    val outdated: Boolean = false,
    /** The station no longer exists. */
    val closed: Boolean = false,
)

/** RS-25: the page of a mating station. */
@HiltViewModel(assistedFactory = MatingStationViewModel.Factory::class)
class MatingStationViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    stations: MatingStationRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): MatingStationViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    val state: StateFlow<MatingStationState> = stations.observe(id).map { station ->
        MatingStationState(
            loading = false, station = station, outdated = station?.seasonEnd?.let { it < today } == true, closed = station == null,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MatingStationState())
}
