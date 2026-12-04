package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MatingStationListState(val loading: Boolean = true, val stations: List<MatingStation> = emptyList())

/** RS-23: the mating stations, by name. */
@HiltViewModel
class MatingStationListViewModel @Inject constructor(stations: MatingStationRepository) : ViewModel() {
    val state: StateFlow<MatingStationListState> = stations.observeAll().map { MatingStationListState(loading = false, stations = it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MatingStationListState())
}
