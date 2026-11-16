package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.calculation.StockEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.StockHistoryLine
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class StockItemState(
    val loading: Boolean = true,
    val summary: StockSummary? = null,
    /** ST-11: bookings and fillings, newest first. */
    val history: List<StockHistoryLine> = emptyList(),
    /** ST-12: the number of bookings that go with the item while the confirmation shows; null without it. */
    val confirmingDeleteBookings: Int? = null,
    /** The item is gone (deleted here or elsewhere): the page should close. */
    val closed: Boolean = false,
)

/** ST-04, ST-11, ST-12: an item with its stock and history; deleting it and marking it inactive. */
@HiltViewModel(assistedFactory = StockItemViewModel.Factory::class)
class StockItemViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val stock: StockRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): StockItemViewModel
    }

    private val confirming = MutableStateFlow<Int?>(null)

    val state: StateFlow<StockItemState> = combine(stock.observeItem(id), stock.observeHistory(id), confirming) { summary, history, confirm ->
        StockItemState(loading = false, summary = summary, history = history, confirmingDeleteBookings = confirm, closed = summary == null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StockItemState())

    fun requestDelete() {
        confirming.value = state.value.history.count { it.entry is StockEntry.Manual }
    }

    fun dismissDelete() {
        confirming.value = null
    }

    fun confirmDelete() {
        confirming.value = null
        viewModelScope.launch { stock.deleteItem(id) }
    }

    fun setActive(active: Boolean) {
        viewModelScope.launch { stock.setActive(id, active) }
    }
}
