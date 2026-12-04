package de.oswaldpitscheider.hivedirector.feature.rearing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingFigures
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** RS-13: the numbers of the series of a year that are not cancelled, and both rates over them. */
data class SeriesTotals(val counts: List<Pair<CountKind, Int>>, val acceptanceRate: Int?, val successRate: Int?)

data class RearingListState(
    val loading: Boolean = true,
    val rows: List<SeriesSummary> = emptyList(),
    /** The years that have series, newest first. */
    val years: List<Int> = emptyList(),
    val year: Int? = null,
    /** RS-13: only while a year is chosen and one of its series has a number. */
    val totals: SeriesTotals? = null,
)

/** RS-03: the rearing series, newest day of grafting first, filtered by year. */
@HiltViewModel
class RearingListViewModel @Inject constructor(
    rearing: RearingRepository,
    queens: QueenRepository,
    colonies: ColonyRepository,
) : ViewModel() {
    private val year = MutableStateFlow<Int?>(null)

    /** RS-16: the series with their laying queens counted from their mating nucs. */
    private val series = combine(rearing.observeSeries(), rearing.observeAllCells()) { series, cells ->
        val nucs = cells.groupBy { it.seriesId }
        series.map { RearingFigures.withNucs(it, nucs[it.meta.id].orEmpty()) }
    }

    val state: StateFlow<RearingListState> = combine(series, references(queens, colonies), year) { all, references, year ->
        val shown = all.filter { year == null || it.graftDate.year == year }
        RearingListState(
            loading = false,
            rows = shown.map(references::summary),
            totals = year?.let { totals(shown) },
            years = all.map { it.graftDate.year }.distinct().sortedDescending(),
            year = year,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RearingListState())

    fun setYear(value: Int?) {
        year.value = value
    }

    private fun totals(series: List<RearingSeries>): SeriesTotals? {
        val sums = RearingFigures.totals(series)
        val counts = entered(sums.grafted, sums.accepted, sums.capped, sums.hatched, sums.laying)
        return if (counts.isEmpty()) null else SeriesTotals(counts, sums.acceptanceRate, sums.successRate)
    }
}
