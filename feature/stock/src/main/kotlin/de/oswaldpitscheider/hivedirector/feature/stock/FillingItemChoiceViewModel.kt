package de.oswaldpitscheider.hivedirector.feature.stock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.StockKind
import de.oswaldpitscheider.hivedirector.core.model.repository.FillingStockItems
import de.oswaldpitscheider.hivedirector.core.model.repository.StockRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.UUID
import javax.inject.Inject

/** ST-06: an item to choose for a slot of the filling. */
data class ItemOption(val id: UUID, val name: String)

data class FillingItemChoiceState(
    val jars: List<ItemOption> = emptyList(),
    val lids: List<ItemOption> = emptyList(),
    val labels: List<ItemOption> = emptyList(),
    /** The name of every live item, inactive ones included; an id that is not here is a deleted item (ST-12). */
    val names: Map<UUID, String> = emptyMap(),
    /** The items of the newest filling that names any, as far as they still exist; null when there are none. */
    val last: FillingStockItems? = null,
)

/** ST-06: the items a filling can take its jars, lids and labels from. */
@HiltViewModel
class FillingItemChoiceViewModel @Inject constructor(stock: StockRepository) : ViewModel() {

    val state: StateFlow<FillingItemChoiceState> = combine(stock.observeSummaries(), stock.observeLastFillingItems()) { summaries, last ->
        val items = summaries.map { it.item }
        fun options(kind: StockKind) = items.filter { it.active && it.kind == kind }.map { ItemOption(it.meta.id, it.name) }
        val known = items.map { it.meta.id }.toSet()
        val usable = last?.let { l -> FillingStockItems(l.jarItemId?.takeIf { it in known }, l.lidItemId?.takeIf { it in known }, l.labelItemId?.takeIf { it in known }) }
        FillingItemChoiceState(
            jars = options(StockKind.JARS),
            lids = options(StockKind.LIDS),
            labels = options(StockKind.LABELS),
            names = items.associate { it.meta.id to it.name },
            last = usable?.takeIf { it.jarItemId != null || it.lidItemId != null || it.labelItemId != null },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FillingItemChoiceState())
}
