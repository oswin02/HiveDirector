package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ColonyStatus
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RearingCell
import de.oswaldpitscheider.hivedirector.core.model.RearingSeries
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingSeriesRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.RearingUpdate
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingCountsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingNucsInput
import de.oswaldpitscheider.hivedirector.core.model.validation.RearingSeriesInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** RS-01 to RS-09: the rearing series, their mating nucs and their tasks (ADR 0112). */
class RoomRearingRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : RearingRepository {
    private val rearing = db.rearingDao()
    private val tasks = db.taskDao()

    /** A task of a new series is invalid; ends the transaction so that nothing of the series stays (RS-06). */
    private class Rollback(val errors: Set<ValidationError>) : RuntimeException()

    override fun observeSeries(): Flow<List<RearingSeries>> = rearing.observeSeries().map { rows -> rows.map { it.toDomain() } }

    override fun observeSeries(id: UUID): Flow<RearingSeries?> = rearing.observeSeriesLive(id).map { it?.toDomain() }

    override fun observeCells(seriesId: UUID): Flow<List<RearingCell>> = rearing.observeCells(seriesId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllCells(): Flow<List<RearingCell>> = rearing.observeAllCells().map { rows -> rows.map { it.toDomain() } }

    override fun observeTasks(seriesId: UUID): Flow<List<Task>> = rearing.observeTasks(seriesId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(request: RearingSeriesRequest): WriteResult<RearingSeries> {
        val stamp = stamp(clock, devices)
        val today = stamp.today(zones.zone())
        return try {
            db.withTransaction {
                validate(request.series, request.series.toEntity(stamp.newMeta(ids)), previous = null).saveWith { series ->
                    rearing.insertSeries(series.toEntity(syncedVersion = null))
                    createTasks(series, request, stamp, today)
                }
            }
        } catch (rollback: Rollback) {
            // An invalid task text is reported like any invalid input, not as an error of the app.
            WriteResult.Rejected(rollback.errors)
        }
    }

    /** RS-06: an ordinary task (WA-03) for each planned step. */
    private suspend fun createTasks(series: RearingSeries, request: RearingSeriesRequest, stamp: RecordStamp, today: LocalDate) {
        for (planned in RearingSchedule.planned(series, today)) {
            val text = request.texts.of(planned.step, series.name)
            val input = TaskInput(colonyId = planned.colonyId, dueDate = planned.date, title = text.title, notes = text.notes, personId = request.personId)
            when (val task = input.toEntity(stamp.newMeta(ids)).keeping { it.copy(rearingSeriesId = series.meta.id, rearingStep = planned.step) }) {
                is Validated.Invalid -> throw Rollback(task.errors)
                is Validated.Valid -> tasks.insert(task.value.toEntity(syncedVersion = null))
            }
        }
    }

    override suspend fun update(id: UUID, input: RearingSeriesInput): WriteResult<RearingUpdate> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rearing.findSeriesLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            // RS-16: with mating nucs their outcomes count, so no laying number is kept or checked.
            val nucs = rearing.findCells(id).isNotEmpty()
            val counts = RearingCountsInput(saved.accepted, saved.capped, saved.hatched, saved.laying.takeUnless { nucs })
            val typed = if (nucs) input.copy(counts = input.counts?.copy(laying = null)) else input
            val checked = validate(input, typed.toEntity(stamp.touch(saved.meta), counts), saved).keeping {
                it.copy(
                    steps = saved.steps,
                    matingStationId = saved.matingStationId, matingStationName = saved.matingStationName, droneColony = saved.droneColony,
                    cancelledDate = saved.cancelledDate,
                )
            }
            when (checked) {
                is Validated.Invalid -> WriteResult.Rejected(checked.errors)
                is Validated.Valid -> {
                    rearing.updateSeries(checked.value.toEntity(row.meta.syncedVersion))
                    WriteResult.Saved(RearingUpdate(checked.value, moveTasks(saved, checked.value, stamp)))
                }
            }
        }
    }

    /** RS-07: moves the open tasks of the series and returns how many changed. */
    private suspend fun moveTasks(before: RearingSeries, after: RearingSeries, stamp: RecordStamp): Int {
        var changed = 0
        for (row in rearing.findOpenTasks(before.meta.id)) {
            val task = row.toDomain()
            val moved = RearingSchedule.moved(task, before, after)
            if (moved != task) {
                tasks.update(moved.copy(meta = stamp.touch(task.meta)).toEntity(row.meta.syncedVersion))
                changed++
            }
        }
        return changed
    }

    override suspend fun cancel(id: UUID, date: LocalDate): WriteResult<RearingSeries> {
        val stamp = stamp(clock, devices)
        if (date > stamp.today(zones.zone())) return WriteResult.Rejected(setOf(ValidationError.DATE_IN_FUTURE))
        return db.withTransaction {
            val row = rearing.findSeriesLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            val cancelled = saved.copy(meta = stamp.touch(saved.meta), cancelledDate = date)
            rearing.updateSeries(cancelled.toEntity(row.meta.syncedVersion))
            deleteOpenTasks(id, stamp)
            WriteResult.Saved(cancelled)
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rearing.findSeriesLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            rearing.updateSeries(saved.copy(meta = stamp.delete(saved.meta)).toEntity(row.meta.syncedVersion))
            rearing.deleteLiveCellsOfSeries(id, stamp.at, stamp.by)
            deleteOpenTasks(id, stamp)
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun addCells(seriesId: UUID, input: RearingNucsInput): WriteResult<List<RearingCell>> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rearing.findSeriesLive(seriesId) ?: return@withTransaction WriteResult.NotFound
            val others = rearing.findCells(seriesId).map { it.toDomain() }
            val checked = input.toEntities({ stamp.newMeta(ids) }, seriesId, stamp.today(zones.zone()), others)
                .withHiveRules(input.hiveIds)
            checked.saveWith { cells ->
                for (cell in cells) rearing.insertCell(cell.toEntity(syncedVersion = null))
                // RS-16: the outcomes of the nucs count from now on.
                val saved = row.toDomain()
                if (saved.laying != null) rearing.updateSeries(saved.copy(meta = stamp.touch(saved.meta), laying = null).toEntity(row.meta.syncedVersion))
            }
        }
    }

    override suspend fun updateCell(id: UUID, input: RearingNucInput): WriteResult<RearingCell> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rearing.findCellLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            val others = rearing.findCells(saved.seriesId).map { it.toDomain() }
            input.toEntity(stamp.touch(saved.meta), saved.seriesId, stamp.today(zones.zone()), others, saved)
                .withHiveRules(listOfNotNull(input.hiveId?.takeIf { it != saved.hiveId }))
                .saveWith { rearing.updateCell(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun deleteCell(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rearing.findCellLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            rearing.updateCell(saved.copy(meta = stamp.delete(saved.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** RS-14, HT-02: the [chosen] hives are hives of the type mating nuc. */
    private suspend fun <T> Validated<T>.withHiveRules(chosen: List<UUID>): Validated<T> {
        val invalid = chosen.any { db.hiveDao().findLive(it)?.toDomain()?.type != HiveType.MATING_NUC }
        return withRules { if (invalid) add(ValidationError.REARING_NUC_HIVE_INVALID) }
    }

    private suspend fun deleteOpenTasks(seriesId: UUID, stamp: RecordStamp) {
        for (row in rearing.findOpenTasks(seriesId)) {
            val task = row.toDomain()
            tasks.update(task.copy(meta = stamp.delete(task.meta)).toEntity(row.meta.syncedVersion))
        }
    }

    /** RS-01: a newly chosen starter or finisher is active, a newly chosen breeder queen exists; kept ones stay. */
    private suspend fun validate(input: RearingSeriesInput, checked: Validated<RearingSeries>, previous: RearingSeries?): Validated<RearingSeries> {
        suspend fun active(id: UUID) = db.colonyDao().findLive(id)?.toDomain()?.status == ColonyStatus.ACTIVE
        val starterBad = input.starterColonyId?.let { it != previous?.starterColonyId && !active(it) } == true
        val finisherBad = input.finisherColonyId?.let { it != previous?.finisherColonyId && !active(it) } == true
        val queenBad = input.breederQueenId?.let { it != previous?.breederQueenId && db.queenDao().findLive(it) == null } == true
        return checked.withRules {
            if (starterBad) add(ValidationError.REARING_STARTER_NOT_ACTIVE)
            if (finisherBad) add(ValidationError.REARING_FINISHER_NOT_ACTIVE)
            if (queenBad) add(ValidationError.QUEEN_NOT_FOUND)
        }
    }
}
