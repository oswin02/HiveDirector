package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestTotals
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

data class BatchRow(val id: UUID, val code: String, val date: LocalDate, val total: Grams)

data class BatchListState(val loading: Boolean = true, val rows: List<BatchRow> = emptyList())

/** The harvest batches, newest extraction first, each with its total (HV-06). */
@HiltViewModel
class BatchListViewModel @Inject constructor(harvest: HarvestRepository) : ViewModel() {
    val state: StateFlow<BatchListState> = combine(harvest.observeBatches(), harvest.observeAllEntries()) { batches, entries ->
        BatchListState(
            loading = false,
            rows = batches.sortedByDescending { it.date }.map { BatchRow(it.meta.id, it.code, it.date, HarvestTotals.batchTotal(it, entries)) },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BatchListState())
}
