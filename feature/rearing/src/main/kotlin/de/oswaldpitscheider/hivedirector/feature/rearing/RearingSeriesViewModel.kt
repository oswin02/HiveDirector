package de.oswaldpitscheider.hivedirector.feature.rearing

import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingFigures
import de.oswaldpitscheider.hivedirector.core.model.RearingOutcome
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingStep
import de.oswaldpitscheider.hivedirector.core.model.calculation.StationSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.ColonyRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.QueenRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.TreatmentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/** RS-04: one task of the series; [colony] is the one it is about now. */
data class SeriesTask(val id: UUID, val title: String, val date: LocalDate, val done: Boolean, val colony: SeriesColony?)

/** RS-14: what a mating nuc is: a hive, or a free number. */
sealed interface NucName {
    data class InHive(val hiveId: UUID, val name: String) : NucName

    data class Number(val label: String) : NucName

    /** SA-13: its hive is deleted. */
    data object DeletedHive : NucName
}

/** RS-14: a mating nuc as the page of its series shows it. */
data class SeriesNuc(val id: UUID, val name: NucName, val givenDate: LocalDate?, val outcome: RearingOutcome)

data class SeriesPage(
    val series: SeriesSummary,
    /** RS-04: days since grafting, negative before it. */
    val day: Long,
    val notes: String?,
    val tasks: List<SeriesTask>,
    /** RS-10. */
    val hints: List<SeriesHint>,
    /** RS-04, RS-14: in the order they were added; only the first ones until all are asked for. */
    val nucs: List<SeriesNuc>,
    val moreNucs: Boolean,
    /** RS-27. */
    val station: SeriesStation? = null,
    /** RS-29. */
    val stationNotice: StationNotice? = null,
    /** RS-31: only with a station that has a fee and with mating nucs. */
    val fee: StationFee? = null,
)

data class RearingSeriesState(
    val loading: Boolean = true,
    val page: SeriesPage? = null,
    val today: LocalDate,
    /** RS-08: the date of the confirmation that is shown, or null. */
    val cancelling: LocalDate? = null,
    /** The series no longer exists. */
    val closed: Boolean = false,
)

/** RS-04, RS-08: the page of a rearing series. */
@HiltViewModel(assistedFactory = RearingSeriesViewModel.Factory::class)
class RearingSeriesViewModel @AssistedInject constructor(
    @Assisted private val id: UUID,
    private val rearing: RearingRepository,
    queens: QueenRepository,
    colonies: ColonyRepository,
    hives: HiveRepository,
    treatments: TreatmentRepository,
    stations: MatingStationRepository,
    clock: Clock,
    zones: TimeZoneProvider,
) : ViewModel() {

    @AssistedFactory
    interface Factory {
        fun create(id: UUID): RearingSeriesViewModel
    }

    private val today = clock.now().atZone(zones.zone()).toLocalDate()
    private val cancelling = MutableStateFlow<LocalDate?>(null)
    private val allNucs = MutableStateFlow(false)

    /** The mating nucs with their hives, and the mating stations. */
    private data class Surroundings(val cells: List<RearingCell>, val hives: List<Hive>, val allNucs: Boolean, val stations: List<MatingStation>)

    private val surroundings = combine(rearing.observeCells(id), hives.observeAll(), allNucs, stations.observeAll(), ::Surroundings)

    val state: StateFlow<RearingSeriesState> = combine(
        combine(rearing.observeSeries(id), surroundings, ::Pair), rearing.observeTasks(id), references(queens, colonies), treatments.observeAll(), cancelling,
    ) { (series, surroundings), tasks, references, treatments, cancelling ->
        val (cells, hiveList, all, stationList) = surroundings
        val page = series?.let {
            val hiveNames = hiveList.associate { hive -> hive.meta.id to hive.displayName }
            val shown = if (all) cells else cells.take(NUCS_SHOWN)
            val station = stationList.find { station -> station.meta.id == it.matingStationId }
            val broughtOn = tasks.firstOrNull { task -> task.rearingStep == RearingStep.TO_STATION && task.doneAt != null }?.dueDate
            SeriesPage(
                series = references.summary(RearingFigures.withNucs(it, cells)),
                day = RearingSchedule.daysSinceGrafting(it.graftDate, today),
                notes = it.notes,
                tasks = tasks.map { task -> SeriesTask(task.meta.id, task.title, task.dueDate, task.doneAt != null, task.colonyId?.let(references::colony)) },
                hints = references.hints(it.graftDate, it.steps, it.starterColonyId, it.finisherColonyId, treatments),
                nucs = shown.map { cell -> SeriesNuc(cell.meta.id, nucName(cell, hiveNames), cell.givenDate, cell.outcome) },
                moreNucs = shown.size < cells.size,
                station = it.matingStationId?.let { id -> SeriesStation(id, it.matingStationName.orEmpty(), it.droneColony, station) },
                stationNotice = stationNotice(it.steps, station?.let { one -> StationSchedule.days(one, it.graftDate, it.steps, broughtOn) }),
                // RS-31: counted from all mating nucs, not those shown. It makes no booking.
                fee = station?.feeCents?.takeIf { cells.isNotEmpty() }?.let { cents -> StationFee(cells.size, cents) },
            )
        }
        RearingSeriesState(loading = false, page = page, today = today, cancelling = cancelling, closed = series == null)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RearingSeriesState(today = today))

    fun showAllNucs() {
        allNucs.value = true
    }

    private fun nucName(cell: RearingCell, hiveNames: Map<UUID, String>): NucName {
        val hiveId = cell.hiveId ?: return NucName.Number(cell.label.orEmpty())
        return hiveNames[hiveId]?.let { NucName.InHive(hiveId, it) } ?: NucName.DeletedHive
    }

    fun requestCancel() {
        cancelling.value = today
    }

    fun pickCancelDate(date: LocalDate) {
        cancelling.value = date
    }

    fun dismissCancel() {
        cancelling.value = null
    }

    fun confirmCancel() {
        val date = cancelling.value ?: return
        cancelling.value = null
        // The date field offers no later day, so a rejection cannot come from the screen.
        viewModelScope.launch { rearing.cancel(id, date) }
    }
}

/** A table inside a page shows at most this many rows until all are asked for (docs/05-ui/ui-patterns.md). */
private const val NUCS_SHOWN = 20
