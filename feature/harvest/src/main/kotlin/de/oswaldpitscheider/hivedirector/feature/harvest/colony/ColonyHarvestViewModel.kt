package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

data class ColonyBatchRow(val batchId: UUID, val code: String, val date: LocalDate, val amount: Grams)

data class YearRow(val year: Int, val amount: Grams)

data class ColonyHarvestState(
    val loading: Boolean = true,
    /** Newest first. */
    val batches: List<ColonyBatchRow> = emptyList(),
    /** Newest first. */
    val years: List<YearRow> = emptyList(),
)

/** The harvest of a colony per batch and per year of extraction (HV-07). Shown on the colony detail. */
@HiltViewModel(assistedFactory = ColonyHarvestViewModel.Factory::class)
class ColonyHarvestViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    harvest: HarvestRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyHarvestViewModel
    }

    // Eagerly: the section stays current while the colony detail is on the back stack.
    val state: StateFlow<ColonyHarvestState> = combine(harvest.observeEntriesOfColony(colonyId), harvest.observeBatches()) { entries, batches ->
        val byBatch = entries.groupBy { it.batchId }
        val rows = batches.filter { it.meta.id in byBatch }
            .sortedByDescending { it.date }
            .map { batch -> ColonyBatchRow(batch.meta.id, batch.code, batch.date, byBatch.getValue(batch.meta.id).sum()) }
        val years = rows.groupBy { it.date.year }.map { (year, list) -> YearRow(year, Grams(list.sumOf { it.amount.value })) }.sortedByDescending { it.year }
        ColonyHarvestState(loading = false, batches = rows, years = years)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyHarvestState())
}

private fun List<HarvestEntry>.sum(): Grams = Grams(sumOf { it.amount.value })
