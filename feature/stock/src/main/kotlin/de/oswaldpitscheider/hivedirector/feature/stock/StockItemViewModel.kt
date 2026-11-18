package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.repository.StockHistoryLine
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockSummary
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

data class StockItemState(
    val loading: Boolean = true,
    val summary: StockSummary? = null,
    /** ST-11: bookings and fillings, newest first. */
    val history: List<StockHistoryLine> = emptyList(),
    /** The item is gone (deleted here or elsewhere): the page should close. */
    val closed: Boolean = false,
)

/** ST-04, ST-11: an item with its stock and history; it is changed, deactivated and deleted in its form (LF-13). */
@HiltViewModel(assistedFactory = StockItemViewModel.Factory::class)
class StockItemViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val stock: StockRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): StockItemViewModel
    }

    val state: StateFlow<StockItemState> = combine(stock.observeItem(id), stock.observeHistory(id)) { summary, history ->
        StockItemState(loading = false, summary = summary, history = history, closed = summary == null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StockItemState())
}
