package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.MatingStation
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.RearingSchedule
import de.oswaldpitscheider.hivedirector.core.model.calculation.SeriesAtStation
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationRequest
import de.oswaldpitscheider.hivedirector.core.model.repository.MatingStationUpdate
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.MatingStationInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

/** RS-23 to RS-28: the mating stations typed by the beekeeper (ADR 0113). */
class RoomMatingStationRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : MatingStationRepository {
    private val stations = db.matingStationDao()
    private val writer = RearingTaskWriter(db, ids)

    override fun observeAll(): Flow<List<MatingStation>> = stations.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<MatingStation?> = stations.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: MatingStationInput): WriteResult<MatingStation> {
        val stamp = stamp(clock, devices)
        return input.toEntity(stamp.newMeta(ids)).saveWith { stations.insert(it.toEntity(syncedVersion = null)) }
    }

    override suspend fun update(id: UUID, request: MatingStationRequest): WriteResult<MatingStationUpdate> {
        val stamp = stamp(clock, devices)
        val write = TaskWrite(request.texts, request.personId, stamp, stamp.today(zones.zone()))
        return try {
            db.withTransaction {
                val row = stations.findLive(id) ?: return@withTransaction WriteResult.NotFound
                val saved = row.toDomain()
                when (val checked = request.station.toEntity(stamp.touch(saved.meta))) {
                    is Validated.Invalid -> WriteResult.Rejected(checked.errors)
                    is Validated.Valid -> {
                        stations.update(checked.value.toEntity(row.meta.syncedVersion))
                        WriteResult.Saved(MatingStationUpdate(checked.value, placeAgain(saved, checked.value, write)))
                    }
                }
            }
        } catch (invalid: InvalidSeriesTask) {
            // An invalid task text is reported like any invalid input, not as an error of the app.
            WriteResult.Rejected(invalid.errors)
        }
    }

    /** RS-28: places the open station tasks of the series of the changed station again. */
    private suspend fun placeAgain(before: MatingStation, after: MatingStation, write: TaskWrite): Int {
        var changed = 0
        for (row in db.rearingDao().findSeriesOfStation(after.meta.id)) {
            val series = row.toDomain()
            val tasks = db.rearingDao().findTasks(series.meta.id).map { it.toDomain() }
            if (!RearingSchedule.concernedByStation(series, tasks, write.today)) continue
            changed += writer.change(SeriesAtStation(series, before), SeriesAtStation(series, after), write)
        }
        return changed
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = stations.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val saved = row.toDomain()
            stations.update(saved.copy(meta = stamp.delete(saved.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
