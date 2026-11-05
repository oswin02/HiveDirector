package de.oswaldpitscheider.hivedirector.feature.hives.apiary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

/** An apiary that can get a shared position. */
data class ApiaryChoice(val id: UUID, val name: String)

data class SharedPositionState(val apiaries: List<ApiaryChoice> = emptyList(), val loading: Boolean = true)

/** AL-05: the apiaries offered, besides a new one, for a position shared from a map app. */
@HiltViewModel
class SharedPositionViewModel @Inject constructor(apiaries: ApiaryRepository) : ViewModel() {
    val state: StateFlow<SharedPositionState> = apiaries.observeAll()
        .map { list -> SharedPositionState(list.sortedWith(compareBy(NaturalOrder) { it.name }).map { ApiaryChoice(it.meta.id, it.name) }, loading = false) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SharedPositionState())
}
