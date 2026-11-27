package de.oswaldpitscheider.hivedirector.feature.hives.colony

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.Treatment
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.RECENT_COLONY_ENTRIES
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.util.UUID

/** One record in the colony history (HM-42). */
sealed interface ColonyHistoryEntry {
    val date: LocalDate

    data class OfInspection(val inspection: Inspection) : ColonyHistoryEntry {
        override val date: LocalDate get() = inspection.date
    }

    data class OfTreatment(val treatment: Treatment) : ColonyHistoryEntry {
        override val date: LocalDate get() = treatment.date
    }

    data class OfHarvest(val entry: HarvestEntry, val batch: HarvestBatch) : ColonyHistoryEntry {
        override val date: LocalDate get() = batch.date
    }

    /** HV-12: a honey removal of the colony. */
    data class OfRemoval(val removal: HarvestRemoval) : ColonyHistoryEntry {
        override val date: LocalDate get() = removal.date
    }

    /** CB-06: combs and boxes given and taken at the colony. */
    data class OfCombChange(val change: CombChange) : ColonyHistoryEntry {
        override val date: LocalDate get() = change.date
    }

    /** FD-09: a feeding of the colony. */
    data class OfFeeding(val feeding: Feeding) : ColonyHistoryEntry {
        override val date: LocalDate get() = feeding.date
    }

    /** [hiveName] is null for a deleted hive (HM-18). */
    data class OfPlacement(val hiveName: String?, val from: LocalDate, val to: LocalDate?) : ColonyHistoryEntry {
        override val date: LocalDate get() = from
    }
}

data class HistoryYear(val year: Int, val entries: List<ColonyHistoryEntry>)

data class ColonyHistoryState(
    val loading: Boolean = true,
    val years: List<HistoryYear> = emptyList(),
    /** HM-45: the latest entries for "Recent" on the colony detail, newest first. */
    val recent: List<ColonyHistoryEntry> = emptyList(),
    /** HM-45: there are older entries than [recent]; "Show all" opens the history. */
    val moreRecent: Boolean = false,
)

/**
 * HM-42: all inspections, combs and boxes (CB-06), feedings (FD-09), treatments, harvest entries and placements of a colony, newest first, grouped by year. The
 * rows of other features are drawn by their slots (ADR 0046).
 */
@HiltViewModel(assistedFactory = ColonyHistoryViewModel.Factory::class)
class ColonyHistoryViewModel @AssistedInject constructor(
    @Assisted private val colonyId: UUID,
    colonies: ColonyRepository,
    hives: HiveRepository,
    inspections: InspectionRepository,
    treatments: TreatmentRepository,
    harvest: HarvestRepository,
    removals: HarvestRemovalRepository,
    combs: CombChangeRepository,
    feedings: FeedingRepository,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(colonyId: UUID): ColonyHistoryViewModel
    }

    // Eagerly: the history stays current after an inspection or treatment opened from it was edited.
    val state: StateFlow<ColonyHistoryState> = combine(
        combine(inspections.observeOfColony(colonyId), combs.observeOfColony(colonyId), feedings.observeOfColony(colonyId), ::Triple),
        treatments.observeOfColony(colonyId),
        combine(harvest.observeEntriesOfColony(colonyId), harvest.observeBatches(), removals.observeOfColony(colonyId), ::Triple),
        colonies.observePlacements(colonyId),
        hives.observeAll(),
    ) { (inspectionList, combList, feedingList), treatmentList, (entries, batches, removalList), placements, hiveList ->
        val batchById = batches.associateBy { it.meta.id }
        val hiveNames = hiveList.associate { it.meta.id to it.displayName }
        val all = inspectionList.map { ColonyHistoryEntry.OfInspection(it) } +
            combList.map { ColonyHistoryEntry.OfCombChange(it) } +
            feedingList.map { ColonyHistoryEntry.OfFeeding(it) } +
            treatmentList.map { ColonyHistoryEntry.OfTreatment(it) } +
            entries.mapNotNull { entry -> batchById[entry.batchId]?.let { ColonyHistoryEntry.OfHarvest(entry, it) } } +
            removalList.map { ColonyHistoryEntry.OfRemoval(it) } +
            placements.map { ColonyHistoryEntry.OfPlacement(hiveNames[it.hiveId], it.from, it.to) }
        val sorted = all.sortedByDescending { it.date }
        val years = sorted.groupBy { it.date.year }.map { (year, list) -> HistoryYear(year, list) }
        ColonyHistoryState(
            loading = false,
            years = years,
            recent = sorted.take(RECENT_COLONY_ENTRIES),
            moreRecent = sorted.size > RECENT_COLONY_ENTRIES,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ColonyHistoryState())
}
