package de.oswaldpitscheider.hivedirector.feature.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyStock
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyStockTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HoneyStockState(
    val loading: Boolean = true,
    /** The batches with stock, or not emptied and changed within 90 days, the newest first (SA-09). */
    val rows: List<BatchStock> = emptyList(),
    val totals: HoneyStockTotals = HoneyStockTotals(emptyMap(), emptyMap()),
)

/** SA-09: the honey stock per batch and in total. */
@HiltViewModel
class HoneyStockViewModel @Inject constructor(honey: HoneyStockRepository, clock: Clock) : ViewModel() {

    private val _state = MutableStateFlow(HoneyStockState())
    val state: StateFlow<HoneyStockState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            honey.observeAll().collect { all ->
                val listed = HoneyStock.listed(all, clock.now()).sortedWith(compareByDescending<BatchStock> { it.batch.date }.thenBy { it.batch.code })
                _state.value = HoneyStockState(loading = false, rows = listed, totals = HoneyStock.totals(listed))
            }
        }
    }
}
