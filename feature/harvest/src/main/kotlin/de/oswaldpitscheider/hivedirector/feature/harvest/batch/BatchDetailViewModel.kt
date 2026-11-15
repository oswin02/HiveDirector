package de.oswaldpitscheider.hivedirector.feature.harvest.batch

import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.CleaningCheck
import de.oswaldpitscheider.hivedirector.core.model.CleaningItem
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestRemovals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HarvestTotals
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyQuality
import de.oswaldpitscheider.hivedirector.core.model.calculation.Verdict
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.AttachmentRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.validation.toInput
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.PersonRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import de.oswaldpitscheider.hivedirector.core.ui.format.formatKilograms
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import de.oswaldpitscheider.hivedirector.core.model.calculation.ApiaryOnDate
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import java.util.UUID

/** Where the honey of an entry came from (HV-03, HV-09). */
sealed interface EntrySource {
    /** [apiaryName]: where the colony's hive stood on the batch date (WA-14); null when unknown. */
    data class Colony(val name: String?, val apiaryName: String? = null) : EntrySource

    data object WholeExtractor : EntrySource

    data object DeletedColony : EntrySource
}

data class EntryRow(val id: UUID, val source: EntrySource, val amount: Grams)

/** HV-26: the container of the batch; a deleted one stays named by the batch. */
sealed interface ContainerLabel {
    data class Named(val name: String) : ContainerLabel

    data object Deleted : ContainerLabel
}

/** HV-22, HV-25: an extraction of the batch with who did it and how many removals went into it. */
data class ExtractionRow(
    val id: UUID,
    val date: LocalDate,
    val personName: String?,
    val amount: Grams,
    val removals: Int,
    /** HQ-15, HQ-16: the cleanings of the day and whether a batch with the mark has none of the room or the equipment. */
    val cleanings: List<CleaningRef> = emptyList(),
    val cleaningMissing: Boolean = false,
    /** HQ-17: the water content in % × 1000, and its verdict against the water limit of the batch (HQ-18). */
    val waterMilli: Int? = null,
    val waterVerdict: Verdict? = null,
)

/** HQ-15: a cleaning of the day of a piece of work, with what it cleaned and checked and the agent. */
data class CleaningRef(val id: UUID, val cleaned: Set<CleaningItem>, val checked: Set<CleaningCheck>, val agent: String?)

/** HQ-07: a filling of the batch. */
data class FillingRow(
    val id: UUID,
    val date: LocalDate,
    val jars: Int,
    val labelFrom: Int?,
    val labelTo: Int?,
    val jarGrams: Int?,
    val cleanings: List<CleaningRef> = emptyList(),
    val cleaningMissing: Boolean = false,
)

/** HQ-09: a re-liquefying of the batch; [aboveLimit] is the honey heated above 40 °C. */
data class LiquefactionRow(val id: UUID, val date: LocalDate, val honeyCelsius: Int, val device: String?, val aboveLimit: Boolean)

/** HQ-03: an analysis of the batch with the number of its lab reports. */
data class AnalysisRow(val id: UUID, val date: LocalDate, val lab: String?, val reports: Int, val outsideLimits: Int)

data class BatchContent(
    val batch: HarvestBatch,
    val total: Grams,
    val entries: List<EntryRow>,
    val extractions: List<ExtractionRow> = emptyList(),
    /** HV-22: the estimated sum of the removals in the extractions; null while there are none. */
    val estimate: Grams? = null,
    /** HV-26: null for a batch in no container. */
    val container: ContainerLabel? = null,
    /** HV-27: the batch is in a container that was not emptied yet. */
    val canEmpty: Boolean = false,
    val emptiedOn: LocalDate? = null,
    /** HV-32: the container whose open tasks the batch shows while it is in it; null otherwise. */
    val tasksOf: UUID? = null,
    /** HQ-03: the analyses, newest first. */
    val analyses: List<AnalysisRow> = emptyList(),
    /** HQ-04: how many values of the latest analysis are outside the limits; null without an analysis. */
    val outsideLimits: Int? = null,
    /** HQ-05 */
    val analysisMissing: Boolean = false,
    /** HQ-19: the mean water content of the extractions and its verdict. */
    val meanWater: Int? = null,
    val meanWaterVerdict: Verdict? = null,
    /** HQ-07, HQ-09: the fillings and the re-liquefyings, newest first. */
    val fillings: List<FillingRow> = emptyList(),
    val liquefactions: List<LiquefactionRow> = emptyList(),
    /** HQ-09: the batch with the mark was heated above 40 °C. */
    val heatedTooHigh: Boolean = false,
    /** HQ-10: the honey of the mark waits in its container for more than two years. */
    val storedTooLong: Boolean = false,
)

/** The amount as typed; null colony means the whole extractor. */
data class EntryForm(val colonyId: UUID? = null, val amountKg: String = "")

data class EntryDialog(
    /** Null for a new entry. */
    val entryId: UUID?,
    val form: EntryForm,
    /** The whole extractor first, then the colonies by name. */
    val colonies: List<Pair<UUID?, String?>>,
    val error: ValidationError? = null,
    /** LF-13: the deletion waits for the confirmation. */
    val confirmingDelete: Boolean = false,
)

data class BatchDetailState(
    val loading: Boolean = true,
    val content: BatchContent? = null,
    val dialog: EntryDialog? = null,
    /** The batch no longer exists, e.g. after it was deleted. */
    val closed: Boolean = false,
)

/** A batch with its total and entries; entries are added and changed in a dialog (HV-03–HV-06, HV-09). */
@HiltViewModel(assistedFactory = BatchDetailViewModel.Factory::class)
class BatchDetailViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val harvest: HarvestRepository,
    extractions: HarvestExtractionRepository,
    removals: HarvestRemovalRepository,
    analyses: HarvestAnalysisRepository,
    attachments: AttachmentRepository,
    fillings: HarvestFillingRepository,
    liquefactions: HarvestLiquefactionRepository,
    cleanings: HarvestCleaningRepository,
    persons: PersonRepository,
    containers: HarvestContainerRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    apiaries: ApiaryRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    private val today = clock.now().atZone(zones.zone()).toLocalDate()

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): BatchDetailViewModel
    }

    private val dialog = MutableStateFlow<EntryDialog?>(null)
    private var options: List<Pair<UUID?, String?>> = listOf(null to "")

    val state: StateFlow<BatchDetailState> = combine(
        harvest.observeBatch(id),
        combine(harvest.observeEntries(id), extractions.observeOfBatch(id), removals.observeAll(), combine(persons.observeAll(), containers.observeAll(), ::Pair), ::Quad),
        combine(
            colonies.observeAll(),
            colonies.observeDisplayNames(),
            ApiaryOnDate.observe(colonies.observeAllPlacements(), hives.observeAllStays(), apiaries.observeAll()),
            ::Triple,
        ),
        dialog,
        combine(combine(analyses.observeOfBatch(id), attachments.observeReportCounts(), ::Pair), fillings.observeOfBatch(id), liquefactions.observeOfBatch(id), cleanings.observeAll(), ::Quad),
    ) { batch, (entries, extractionList, removalList, peopleAndContainers), (colonyList, displayNames, apiaryOn), dialog, (analysisAndReports, fillingList, liquefactionList, cleaningList) ->
        val (analysisList, reportCounts) = analysisAndReports
        fun refs(date: LocalDate) = HoneyQuality.cleaningsOn(date, cleaningList).map { CleaningRef(it.meta.id, it.cleaned, it.checked, it.agent) }
        fun missing(date: LocalDate) = batch?.qualityMark == true && HoneyQuality.cleaningMissing(date, cleaningList)
        val (people, containerList) = peopleAndContainers
        val live = colonyList.map { it.meta.id }.toSet()
        // LO-07, LO-08: by display name in natural order, colonies without one last.
        options = listOf<Pair<UUID?, String?>>(null to "") +
            colonyList.map { it.meta.id to displayNames[it.meta.id] }.sortedWith(compareBy(nullsLast(NaturalOrder)) { it.second })
        if (batch == null) {
            BatchDetailState(loading = false, closed = true)
        } else {
            val rows = entries.map { entry ->
                val source = when (val colonyId = entry.colonyId) {
                    null -> EntrySource.WholeExtractor
                    else -> if (colonyId in live) EntrySource.Colony(displayNames[colonyId], apiaryOn.of(colonyId, batch.date)) else EntrySource.DeletedColony
                }
                EntryRow(entry.meta.id, source, entry.amount)
            }
            val names = people.associate { it.meta.id to it.name }
            val extractionRows = extractionList.map { extraction ->
                ExtractionRow(
                    extraction.meta.id, extraction.date, extraction.personId?.let(names::get), extraction.amount, HarvestRemovals.of(extraction.meta.id, removalList).size,
                    cleanings = refs(extraction.date), cleaningMissing = missing(extraction.date),
                    waterMilli = extraction.waterMilli, waterVerdict = extraction.waterMilli?.let { HoneyQuality.waterVerdict(it, batch) },
                )
            }
            val analysisRows = analysisList.map { AnalysisRow(it.meta.id, it.date, it.lab, reportCounts[it.meta.id] ?: 0, HoneyQuality.outsideLimits(it, batch)) }
            val mean = HoneyQuality.meanWater(extractionList)
            val taken = extractionList.flatMap { HarvestRemovals.of(it.meta.id, removalList) }
            BatchDetailState(
                loading = false,
                content = BatchContent(
                    batch, HarvestTotals.batchTotal(batch, entries, extractionList), rows, extractionRows,
                    estimate = taken.takeIf { it.isNotEmpty() }?.let(HarvestRemovals::estimatedSum),
                    container = batch.containerId?.let { containerId -> containerList.firstOrNull { it.meta.id == containerId }?.let { ContainerLabel.Named(it.name) } ?: ContainerLabel.Deleted },
                    canEmpty = batch.containerId != null && batch.emptiedOn == null,
                    emptiedOn = batch.emptiedOn,
                    tasksOf = batch.containerId?.takeIf { batch.emptiedOn == null },
                    analyses = analysisRows,
                    outsideLimits = HoneyQuality.latest(analysisList)?.let { HoneyQuality.outsideLimits(it, batch) },
                    analysisMissing = HoneyQuality.analysisMissing(batch, analysisList, today),
                    meanWater = mean,
                    meanWaterVerdict = mean?.let { HoneyQuality.waterVerdict(it, batch) },
                    fillings = fillingList.map { FillingRow(it.meta.id, it.date, it.jars, it.labelFrom, it.labelTo, it.jarGrams, refs(it.date), missing(it.date)) },
                    liquefactions = liquefactionList.map { LiquefactionRow(it.meta.id, it.date, it.honeyCelsius, it.device, HoneyQuality.aboveHeatLimit(it.honeyCelsius)) },
                    heatedTooHigh = HoneyQuality.heatedTooHigh(batch, liquefactionList),
                    storedTooLong = HoneyQuality.storedTooLong(batch, extractionList, today),
                ),
                dialog = dialog,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, BatchDetailState())

    /** HV-27: the container is free from today; the batch keeps it. */
    fun emptyContainer() {
        viewModelScope.launch {
            val batch = harvest.observeBatch(id).first() ?: return@launch
            if (batch.containerId == null || batch.emptiedOn != null) return@launch
            harvest.updateBatch(id, batch.toInput().copy(emptiedOn = today))
        }
    }

    fun addEntry() = dialog.update { EntryDialog(entryId = null, form = EntryForm(), colonies = options) }

    fun openEntry(entryId: UUID) {
        viewModelScope.launch {
            val entry = harvest.observeEntries(id).first().find { it.meta.id == entryId } ?: return@launch
            dialog.value = EntryDialog(entryId, EntryForm(entry.colonyId, formatKilograms(entry.amount, Locale.getDefault())), options)
        }
    }

    fun updateEntry(form: EntryForm) = dialog.update { it?.copy(form = form) }

    fun dismissEntry() = dialog.update { null }

    /** With [next], the dialog stays open for the next colony in the list, as after an extraction of many colonies. */
    fun saveEntry(next: Boolean) {
        val current = dialog.value ?: return
        val input = HarvestEntryInput(id, current.form.colonyId, current.form.amountKg)
        viewModelScope.launch {
            val result = current.entryId?.let { harvest.updateEntry(it, input) } ?: harvest.createEntry(input)
            dialog.value = when (result) {
                is WriteResult.Rejected -> current.copy(error = result.errors.first())
                is WriteResult.Saved, WriteResult.NotFound ->
                    if (next) EntryDialog(null, EntryForm(colonyId = current.colonies.after(current.form.colonyId)), current.colonies) else null
            }
        }
    }

    fun requestDeleteEntry() = dialog.update { it?.copy(confirmingDelete = true) }

    fun dismissDeleteEntry() = dialog.update { it?.copy(confirmingDelete = false) }

    fun deleteEntry() {
        val entryId = dialog.value?.entryId ?: return
        viewModelScope.launch {
            harvest.deleteEntry(entryId)
            dialog.value = null
        }
    }
}

private fun List<Pair<UUID?, String?>>.after(colonyId: UUID?): UUID? {
    val index = indexOfFirst { it.first == colonyId }
    return getOrNull(index + 1)?.first
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
