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
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyRemovals
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.OwnHiveTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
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

/** HV-12: a removal of the colony as the section shows it. */
data class RemovalRow(
    val id: UUID,
    val date: LocalDate,
    val combs: Int?,
    /** The estimate or the amount entered (HV-17); null while neither exists. */
    val amount: Grams?,
    val amountEntered: Boolean,
    val honeyType: String?,
    /** The removal went into an extraction that still exists (HV-22). */
    val extracted: Boolean,
    /** The code of the batch of that extraction (HV-12); null while it is open. */
    val batchCode: String? = null,
    /** HV-25: who removed the honey; null when nobody was given. */
    val personName: String? = null,
)

data class ColonyHarvestState(
    val loading: Boolean = true,
    /** HV-12: the latest removals, newest first. */
    val removals: List<RemovalRow> = emptyList(),
    /** HV-18: honey can be removed from the colony's hive type; false hides the button "Record removal". */
    val canRecord: Boolean = true,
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
    removals: HarvestRemovalRepository,
    extractions: HarvestExtractionRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    ownTypes: OwnHiveTypeRepository,
    typeSettings: HiveTypeSettingRepository,
    apiaries: ApiaryRepository,
    persons: PersonRepository,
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
        combine(harvest.observeEntriesOfColony(colonyId), harvest.observeBatches(), removals.observeOfColony(colonyId), extractions.observeAll(), ::Quad),
        ApiaryOnDate.observe(colonies.observePlacements(colonyId), hives.observeAllStays(), apiaries.observeAll()),
        combine(colonies.observeOpenPlacements(), hives.observeAll(), ownTypes.observeAll(), typeSettings.observeAll()) { placements, hiveList, own, changed ->
            HoneyRemovals.allowed(colonyId, placements, hiveList, own, changed)
        },
        persons.observeAll(),
    ) { (entries, batches, removalList, extractionList), apiaryOn, canRecord, people ->
        val names = people.associate { it.meta.id to it.name }
        val byBatch = entries.groupBy { it.batchId }
        val rows = batches.filter { it.meta.id in byBatch }
            .sortedByDescending { it.date }
            .map { batch ->
                ColonyBatchRow(batch.meta.id, batch.code, batch.date, byBatch.getValue(batch.meta.id).sum(), apiaryOn.of(colonyId, batch.date))
            }
        // HV-07: per year, the entries of the colony in batches plus the amounts of its removals.
        val yearly = rows.groupBy { it.date.year }.mapValues { (_, list) -> list.sumOf { it.amount.value } }.toMutableMap()
        removalList.groupBy { it.date.year }.forEach { (year, list) ->
            yearly[year] = (yearly[year] ?: 0) + list.sumOf { it.amount?.value ?: 0 }
        }
        val years = yearly.map { (year, grams) -> YearRow(year, Grams(grams)) }.sortedByDescending { it.year }
        ColonyHarvestState(
            loading = false,
            removals = removalList.filter { it.date.year >= firstYear }.map { removal ->
                val batchId = extractionList.firstOrNull { it.meta.id == removal.extractionId }?.batchId
                val code = batches.firstOrNull { it.meta.id == batchId }?.code
                RemovalRow(
                    removal.meta.id, removal.date, removal.combs, removal.amount, removal.amountEntered, removal.honeyType, batchId != null, code,
                    removal.personId?.let(names::get),
                )
            },
            canRecord = canRecord,
            batches = rows.filter { it.date.year >= firstYear },
            years = years.filter { it.year >= firstYear },
            more = rows.any { it.date.year < firstYear } || removalList.any { it.date.year < firstYear },
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyHarvestState())
}

private fun List<HarvestEntry>.sum(): Grams = Grams(sumOf { it.amount.value })

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
