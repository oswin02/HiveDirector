package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.Inspection
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.InspectionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.InspectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomInspectionRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : InspectionRepository {
    private val inspections = db.inspectionDao()

    override fun observeOfColony(colonyId: UUID): Flow<List<Inspection>> =
        inspections.observeLiveOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAll(): Flow<List<Inspection>> = inspections.observeAllLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeLatestPerColony(): Flow<List<Inspection>> =
        inspections.observeLatestLivePerColony().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Inspection?> = inspections.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: InspectionInput): WriteResult<Inspection> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { inspections.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: InspectionInput): WriteResult<Inspection> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = inspections.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input, stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { inspections.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = inspections.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val inspection = row.toDomain()
            inspections.update(inspection.copy(meta = stamp.delete(inspection.meta)).toEntity(row.meta.syncedVersion))
            // AT-09: the photos share the inspection's deletedAt, so they come back with it.
            db.attachmentDao().deleteLiveOfInspection(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: InspectionInput, meta: RecordMeta, today: LocalDate): Validated<Inspection> {
        val colonyLive = db.colonyDao().findLive(input.colonyId) != null
        // IN-06: the hive of the placement on the inspection date, determined on every save.
        val placements = db.colonyPlacementDao().findLiveOfColony(input.colonyId).map { it.toDomain() }
        val hiveId = Placements.hiveOn(input.colonyId, input.date, placements)
        return input.toEntity(meta, today, hiveId).withRules {
            if (!colonyLive) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
