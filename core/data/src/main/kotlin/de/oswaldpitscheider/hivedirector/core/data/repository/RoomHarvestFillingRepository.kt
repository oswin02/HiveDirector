package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestFilling
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestFillingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestFillingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomHarvestFillingRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestFillingRepository {
    private val rows = db.harvestFillingDao()

    override fun observeAll(): Flow<List<HarvestFilling>> = rows.observeAllLive().map { list -> list.map { it.toDomain() } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestFilling>> = rows.observeLiveOfBatch(batchId).map { list -> list.map { it.toDomain() } }

    override suspend fun create(input: HarvestFillingInput): WriteResult<HarvestFilling> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { rows.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HarvestFillingInput): WriteResult<HarvestFilling> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rows.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input.copy(batchId = row.batchId), stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { rows.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rows.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val record = row.toDomain()
            rows.update(record.copy(meta = stamp.delete(record.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: HarvestFillingInput, meta: RecordMeta, today: LocalDate): Validated<HarvestFilling> {
        val batchMissing = db.harvestBatchDao().findLive(input.batchId) == null
        return input.toEntity(meta, today).withRules { if (batchMissing) add(ValidationError.BATCH_NOT_FOUND) }
    }
}
