package de.oswaldpitscheider.hivedirector.feature.queens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.RemovalYield
import de.oswaldpitscheider.hivedirector.core.model.calculation.RemovalYields
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** BT-08: the colony shows this many years with a removal. */
internal const val YIELD_YEARS = 3

data class ColonyYieldState(val loading: Boolean = true, val years: List<RemovalYield> = emptyList())

/** BT-08: the yield of the colony in its last years with a removal, with the quotient to the operation's average. */
@HiltViewModel(assistedFactory = ColonyYieldViewModel.Factory::class)
class ColonyYieldViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    removals: HarvestRemovalRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyYieldViewModel
    }

    val state: StateFlow<ColonyYieldState> = removals.observeAll()
        .map { list -> ColonyYieldState(loading = false, years = RemovalYields.ofColony(colonyId, list).take(YIELD_YEARS)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ColonyYieldState())
}
