package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestLiquefaction
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestLiquefactionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestLiquefactionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomHarvestLiquefactionRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestLiquefactionRepository {
    private val rows = db.harvestLiquefactionDao()

    override fun observeAll(): Flow<List<HarvestLiquefaction>> = rows.observeAllLive().map { list -> list.map { it.toDomain() } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestLiquefaction>> = rows.observeLiveOfBatch(batchId).map { list -> list.map { it.toDomain() } }

    override suspend fun create(input: HarvestLiquefactionInput): WriteResult<HarvestLiquefaction> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { rows.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HarvestLiquefactionInput): WriteResult<HarvestLiquefaction> {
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

    private suspend fun validate(input: HarvestLiquefactionInput, meta: RecordMeta, today: LocalDate): Validated<HarvestLiquefaction> {
        val batchMissing = db.harvestBatchDao().findLive(input.batchId) == null
        return input.toEntity(meta, today).withRules { if (batchMissing) add(ValidationError.BATCH_NOT_FOUND) }
    }
}
