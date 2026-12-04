package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class RearingListState(
    val loading: Boolean = true,
    val rows: List<SeriesSummary> = emptyList(),
    /** The years that have series, newest first. */
    val years: List<Int> = emptyList(),
    val year: Int? = null,
)

/** RS-03: the rearing series, newest day of grafting first, filtered by year. */
@HiltViewModel
class RearingListViewModel @Inject constructor(
    rearing: RearingRepository,
    queens: QueenRepository,
    colonies: ColonyRepository,
) : ViewModel() {
    private val year = MutableStateFlow<Int?>(null)

    val state: StateFlow<RearingListState> = combine(rearing.observeSeries(), references(queens, colonies), year) { all, references, year ->
        RearingListState(
            loading = false,
            rows = all.filter { year == null || it.graftDate.year == year }.map(references::summary),
            years = all.map { it.graftDate.year }.distinct().sortedDescending(),
            year = year,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RearingListState())

    fun setYear(value: Int?) {
        year.value = value
    }
}
