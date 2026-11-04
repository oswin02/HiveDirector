package de.oswaldpitscheider.hivedirector.feature.harvest.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryOnDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** [apiaryName]: where the colony's hive stood on the batch date (WA-14); null when unknown. */
data class ColonyBatchRow(val batchId: UUID, val code: String, val date: LocalDate, val amount: Grams, val apiaryName: String? = null)

data class YearRow(val year: Int, val amount: Grams)

data class ColonyHarvestState(
    val loading: Boolean = true,
    /** Newest first. */
    val batches: List<ColonyBatchRow> = emptyList(),
    /** Newest first. */
    val years: List<YearRow> = emptyList(),
    /** HM-41: older harvest is left out; "Show all" opens the colony history. */
    val more: Boolean = false,
)

/** The harvest of a colony per batch and per year of extraction (HV-07). Shown on the colony detail. */
@HiltViewModel(assistedFactory = ColonyHarvestViewModel.Factory::class)
class ColonyHarvestViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    harvest: HarvestRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyHarvestViewModel
    }

    /** HM-41: the harvest of this and last year is shown; the colony history has all of it. */
    private val firstYear = clock.now().atZone(zones.zone()).year - 1

    // Eagerly: the section stays current while the colony detail is on the back stack.
    val state: StateFlow<ColonyHarvestState> = combine(
        harvest.observeEntriesOfColony(colonyId),
        harvest.observeBatches(),
        ApiaryOnDate.observe(colonies.observePlacements(colonyId), hives.observeAllStays(), apiaries.observeAll()),
    ) { entries, batches, apiaryOn ->
        val byBatch = entries.groupBy { it.batchId }
        val rows = batches.filter { it.meta.id in byBatch }
            .sortedByDescending { it.date }
            .map { batch ->
                ColonyBatchRow(batch.meta.id, batch.code, batch.date, byBatch.getValue(batch.meta.id).sum(), apiaryOn.of(colonyId, batch.date))
            }
        val years = rows.groupBy { it.date.year }.map { (year, list) -> YearRow(year, Grams(list.sumOf { it.amount.value })) }.sortedByDescending { it.year }
        ColonyHarvestState(
            loading = false,
            batches = rows.filter { it.date.year >= firstYear },
            years = years.filter { it.year >= firstYear },
            more = rows.any { it.date.year < firstYear },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyHarvestState())
}

private fun List<HarvestEntry>.sum(): Grams = Grams(sumOf { it.amount.value })
