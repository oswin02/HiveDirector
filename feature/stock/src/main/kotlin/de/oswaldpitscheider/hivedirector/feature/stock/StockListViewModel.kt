package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.StockUnit
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.StockSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject

/** ST-09: one row of the stock list. */
data class StockRow(
    val id: UUID,
    val name: String,
    val kind: StockKind,
    val unit: StockUnit,
    val levelMilli: Int,
    val place: String?,
    val low: Boolean,
    val negative: Boolean,
    val active: Boolean,
)

data class StockListState(
    val loading: Boolean = true,
    val query: String = "",
    val onlyLow: Boolean = false,
    val showInactive: Boolean = false,
    /** By kind in the order of [StockKind], then by name, ignoring case. */
    val rows: List<StockRow> = emptyList(),
    /** Whether the operation has any item at all, so an empty search can be told from an empty stock. */
    val any: Boolean = false,
    /** ST-10: the active items at or below their minimum. */
    val lowCount: Int = 0,
)

/** ST-09, ST-10: the active items by kind and name with their stock, searched by name and place. */
@HiltViewModel
class StockListViewModel @Inject constructor(stock: StockRepository) : ViewModel() {

    private data class Filters(val query: String = "", val onlyLow: Boolean = false, val showInactive: Boolean = false)

    private val filters = MutableStateFlow(Filters())

    val state: StateFlow<StockListState> = combine(stock.observeSummaries(), filters) { list, f ->
        StockListState(
            loading = false,
            query = f.query,
            onlyLow = f.onlyLow,
            showInactive = f.showInactive,
            rows = list
                .filter { (f.showInactive || it.item.active) && (!f.onlyLow || it.low) && it.matches(f.query) }
                .sortedWith(compareBy({ it.item.kind.ordinal }, { it.item.name.lowercase() }))
                .map { it.toRow() },
            any = list.isNotEmpty(),
            lowCount = list.count { it.low },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, StockListState())

    fun search(text: String) = filters.update { it.copy(query = text) }

    fun setOnlyLow(onlyLow: Boolean) = filters.update { it.copy(onlyLow = onlyLow) }

    fun setShowInactive(show: Boolean) = filters.update { it.copy(showInactive = show) }
}

private fun StockSummary.matches(query: String): Boolean {
    val text = query.trim().lowercase()
    return text.isEmpty() || text in item.name.lowercase() || text in item.place.orEmpty().lowercase()
}

private fun StockSummary.toRow() = StockRow(
    id = item.meta.id,
    name = item.name,
    kind = item.kind,
    unit = item.unit,
    levelMilli = levelMilli,
    place = item.place,
    low = low,
    negative = negative,
    active = item.active,
)
