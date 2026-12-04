package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/** [name] is null once loaded when the series is deleted (SA-13). */
data class SeriesLinkState(val loading: Boolean = true, val name: String? = null)

/** RS-09: the series a task or another record names. */
@HiltViewModel(assistedFactory = RearingSeriesLinkViewModel.Factory::class)
class RearingSeriesLinkViewModel @AssistedInject constructor(
    @Assisted id: UUID,
    rearing: RearingRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): RearingSeriesLinkViewModel
    }

    val state: StateFlow<SeriesLinkState> = rearing.observeSeries(id)
        .map { SeriesLinkState(loading = false, name = it?.name) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, SeriesLinkState())
}
