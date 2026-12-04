package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.HivesInRearing
import de.oswaldpitscheider.hivedirector.core.model.calculation.NucSeries
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** RS-15, RS-20: the running series a hive is a mating nuc of; none in the simple view. */
@HiltViewModel(assistedFactory = HiveRearingSeriesViewModel.Factory::class)
class HiveRearingSeriesViewModel @AssistedInject constructor(
    @Assisted id: UUID,
    inRearing: HivesInRearing,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): HiveRearingSeriesViewModel
    }

    val series: StateFlow<List<NucSeries>> = inRearing.observe()
        .map { it[id].orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
}
