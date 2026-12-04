package de.oswaldpitscheider.hivedirector.core.testing

import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingUpdate
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingCountsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/**
 * In-memory series, mating nucs and tasks of series, ordered like the database; "today" is [TODAY]. Writes follow the input
 * rules and [RearingSchedule]; the rules about colonies and queens belong to the real repository.
 */
class FakeRearingRepository : RearingRepository {
    val series = MutableStateFlow<List<RearingSeries>>(emptyList())
    val cells = MutableStateFlow<List<RearingCell>>(emptyList())
    val tasks = MutableStateFlow<List<Task>>(emptyList())

    override fun observeSeries(): Flow<List<RearingSeries>> =
        series.map { list -> list.sortedWith(compareByDescending<RearingSeries> { it.graftDate }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }) }

    override fun observeSeries(id: UUID): Flow<RearingSeries?> = series.map { list -> list.find { it.meta.id == id } }

    override fun observeCells(seriesId: UUID): Flow<List<RearingCell>> = observeAllCells().map { list -> list.filter { it.seriesId == seriesId } }

    override fun observeAllCells(): Flow<List<RearingCell>> =
        combine(series, cells) { all, list -> list.filter { cell -> all.any { it.meta.id == cell.seriesId } } }

    override fun observeTasks(seriesId: UUID): Flow<List<Task>> =
        tasks.map { list -> list.filter { it.rearingSeriesId == seriesId }.sortedWith(compareBy({ it.dueDate }, { it.title })) }

    /** The requests that created a series, in order. */
    val requests = mutableListOf<RearingSeriesRequest>()

    override suspend fun create(request: RearingSeriesRequest): WriteResult<RearingSeries> =
        when (val result = request.series.toEntity(testMeta())) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                requests += request
                val made = result.value
                series.value = series.value + made
                tasks.value = tasks.value + RearingSchedule.planned(made, TODAY).map {
                    val text = request.texts.of(it.step, made.name)
                    Task(testMeta(), it.colonyId, it.date, text.title, text.notes, personId = request.personId, rearingSeriesId = made.meta.id, rearingStep = it.step)
                }
                WriteResult.Saved(made)
            }
        }

    override suspend fun update(id: UUID, input: RearingSeriesInput): WriteResult<RearingUpdate> {
        val saved = series.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val nucs = cells.value.any { it.seriesId == id }
        // RS-16: a series with mating nucs keeps no laying number.
        val counts = RearingCountsInput(saved.accepted, saved.capped, saved.hatched, saved.laying.takeUnless { nucs })
        val checked = if (nucs) input.copy(counts = input.counts?.copy(laying = null)) else input
        return when (val result = checked.toEntity(saved.meta.touch(CHANGED_AT, TEST_DEVICE), counts)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                val changed = result.value.copy(
                    steps = saved.steps,
                    matingStationId = saved.matingStationId, matingStationName = saved.matingStationName, droneColony = saved.droneColony,
                    cancelledDate = saved.cancelledDate,
                )
                replace(changed)
                var count = 0
                tasks.value = tasks.value.map { task ->
                    if (task.rearingSeriesId != id || task.doneAt != null) return@map task
                    RearingSchedule.moved(task, saved, changed).also { if (it != task) count++ }
                }
                WriteResult.Saved(RearingUpdate(changed, count))
            }
        }
    }

    override suspend fun cancel(id: UUID, date: LocalDate): WriteResult<RearingSeries> {
        if (date > TODAY) return WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE))
        val saved = series.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val cancelled = saved.copy(meta = saved.meta.touch(CHANGED_AT, TEST_DEVICE), cancelledDate = date)
        replace(cancelled)
        deleteOpenTasks(id)
        return WriteResult.Saved(cancelled)
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        if (series.value.none { it.meta.id == id }) return WriteResult.NotFound
        series.value = series.value.filterNot { it.meta.id == id }
        cells.value = cells.value.filterNot { it.seriesId == id }
        deleteOpenTasks(id)
        return WriteResult.Saved(Unit)
    }

    override suspend fun addCells(seriesId: UUID, input: RearingNucsInput): WriteResult<List<RearingCell>> {
        val saved = series.value.find { it.meta.id == seriesId } ?: return WriteResult.NotFound
        val others = cells.value.filter { it.seriesId == seriesId }
        return when (val result = input.toEntities({ testMeta() }, seriesId, TODAY, others)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                cells.value = cells.value + result.value
                if (saved.laying != null) replace(saved.copy(meta = saved.meta.touch(CHANGED_AT, TEST_DEVICE), laying = null))
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun updateCell(id: UUID, input: RearingNucInput): WriteResult<RearingCell> {
        val saved = cells.value.find { it.meta.id == id } ?: return WriteResult.NotFound
        val others = cells.value.filter { it.seriesId == saved.seriesId }
        return when (val result = input.toEntity(saved.meta.touch(CHANGED_AT, TEST_DEVICE), saved.seriesId, TODAY, others, saved)) {
            is Validated.Invalid -> WriteResult.Rejected(result.errors)
            is Validated.Valid -> {
                cells.value = cells.value.map { if (it.meta.id == id) result.value else it }
                WriteResult.Saved(result.value)
            }
        }
    }

    override suspend fun deleteCell(id: UUID): WriteResult<Unit> {
        if (cells.value.none { it.meta.id == id }) return WriteResult.NotFound
        cells.value = cells.value.filterNot { it.meta.id == id }
        return WriteResult.Saved(Unit)
    }

    private fun replace(changed: RearingSeries) {
        series.value = series.value.map { if (it.meta.id == changed.meta.id) changed else it }
    }

    private fun deleteOpenTasks(seriesId: UUID) {
        tasks.value = tasks.value.filterNot { it.rearingSeriesId == seriesId && it.doneAt == null }
    }
}

/** In-memory mating stations, by name. */
class FakeMatingStationRepository : MatingStationRepository {
    val stations = MutableStateFlow<List<MatingStation>>(emptyList())

    override fun observeAll(): Flow<List<MatingStation>> = stations.map { list -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }) }

    override fun observe(id: UUID): Flow<MatingStation?> = stations.map { list -> list.find { it.meta.id == id } }
}
