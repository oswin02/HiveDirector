package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestTotals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyQuality
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** [analysisMissing]: HQ-05, a batch with the mark and no analysis in its year. */
data class BatchRow(val id: UUID, val code: String, val date: LocalDate, val total: Grams, val analysisMissing: Boolean = false,
    /** HQ-09: the batch with the mark was heated above 40 °C. */
    val heatedTooHigh: Boolean = false,
    /** HQ-10: the honey of the mark waits in its container for more than two years. */
    val storedTooLong: Boolean = false,
)

data class BatchListState(
    val loading: Boolean = true,
    val rows: List<BatchRow> = emptyList(),
    /** HV-15, HV-21: how many removals are in no extraction. */
    val notExtracted: Int = 0,
)

/** The harvest batches, newest first, each with its total (HV-06), and how many removals wait for an extraction (HV-21). */
@HiltViewModel
class BatchListViewModel @Inject constructor(
    harvest: HarvestRepository,
    extractions: HarvestExtractionRepository,
    removals: HarvestRemovalRepository,
    analyses: HarvestAnalysisRepository,
    liquefactions: HarvestLiquefactionRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {
    val state: StateFlow<BatchListState> = combine(
        harvest.observeBatches(), harvest.observeAllEntries(), extractions.observeAll(), removals.observeAll(),
        combine(analyses.observeAll(), liquefactions.observeAll(), ::Pair),
    ) { batches, entries, extractionList, removalList, (analysisList, liquefactionList) ->
        val today = clock.now().atZone(zones.zone()).toLocalDate()
        BatchListState(
            loading = false,
            rows = batches.sortedByDescending { it.date }.map {
                BatchRow(it.meta.id, it.code, it.date, HarvestTotals.batchTotal(it, entries, extractionList), HoneyQuality.analysisMissing(it, analysisList, today),
                    HoneyQuality.heatedTooHigh(it, liquefactionList), HoneyQuality.storedTooLong(it, extractionList, today),
                )
            },
            notExtracted = HarvestRemovals.open(removalList, extractionList).size,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BatchListState())
}
