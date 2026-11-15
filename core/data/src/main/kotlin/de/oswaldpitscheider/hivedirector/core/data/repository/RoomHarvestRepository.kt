package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestBatch
import de.oswaldpitscheider.hivedirector.core.model.HarvestEntry
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestBatchInput
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestEntryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import java.time.LocalDate
import javax.inject.Inject

class RoomHarvestRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestRepository {
    private val batches = db.harvestBatchDao()
    private val entries = db.harvestEntryDao()

    override fun observeBatches(): Flow<List<HarvestBatch>> = batches.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeBatch(id: UUID): Flow<HarvestBatch?> = batches.observeLive(id).map { it?.toDomain() }

    override fun observeEntries(batchId: UUID): Flow<List<HarvestEntry>> =
        entries.observeLiveOfBatch(batchId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllEntries(): Flow<List<HarvestEntry>> = entries.observeAllLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeEntriesOfColony(colonyId: UUID): Flow<List<HarvestEntry>> =
        entries.observeLiveOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun createBatch(input: HarvestBatchInput): WriteResult<HarvestBatch> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { batches.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun updateBatch(id: UUID, input: HarvestBatchInput): WriteResult<HarvestBatch> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = batches.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input, stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()), row.containerId).saveWith { batches.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun deleteBatch(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = batches.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val batch = row.toDomain()
            batches.update(batch.copy(meta = stamp.delete(batch.meta)).toEntity(row.meta.syncedVersion))
            // HV-08, HV-24: the entries and extractions share the batch's deletedAt, so they can be restored together (ADR 0010).
            entries.deleteLiveOfBatch(id, stamp.at, stamp.by)
            db.harvestExtractionDao().deleteLiveOfBatch(id, stamp.at, stamp.by)
            // HQ-12: the analyses with their lab reports, the fillings and the re-liquefyings as well, all with the batch's deletedAt.
            db.attachmentDao().deleteLiveOfBatchAnalyses(id, stamp.at, stamp.by)
            db.harvestAnalysisDao().deleteLiveOfBatch(id, stamp.at, stamp.by)
            db.harvestFillingDao().deleteLiveOfBatch(id, stamp.at, stamp.by)
            db.harvestLiquefactionDao().deleteLiveOfBatch(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun createEntry(input: HarvestEntryInput): WriteResult<HarvestEntry> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), previousColonyId = null).saveWith { entries.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun updateEntry(id: UUID, input: HarvestEntryInput): WriteResult<HarvestEntry> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = entries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input, stamp.touch(row.meta.toDomain()), previousColonyId = row.colonyId)
                .saveWith { entries.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun deleteEntry(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = entries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val entry = row.toDomain()
            entries.update(entry.copy(meta = stamp.delete(entry.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: HarvestBatchInput, meta: RecordMeta, today: LocalDate, previousContainerId: UUID? = null): Validated<HarvestBatch> {
        val others = batches.findAllLive().filter { it.meta.id != meta.id }
        val containerId = input.containerId
        // HV-26: a free container; HV-27: an emptied batch holds none. The container a batch names already may be gone.
        val unusable = containerId != null && input.emptiedOn == null &&
            (others.any { it.containerId == containerId && it.emptiedOn == null } ||
                (containerId != previousContainerId && db.harvestContainerDao().findLive(containerId) == null))
        return input.toEntity(meta, today).withRules {
            if (unusable) add(ValidationError.CONTAINER_NOT_FREE)
            // HV-02, compared in Kotlin because SQLite ignores case for ASCII letters only.
            val code = input.code?.trim()
            if (code != null && others.any { it.code.equals(code, ignoreCase = true) }) add(ValidationError.BATCH_CODE_TAKEN)
        }
    }

    /**
     * The batch must be live. A new or changed colony must be live; an unchanged one is not checked,
     * so entries of a deleted colony can still be corrected (HV-09).
     */
    private suspend fun validate(input: HarvestEntryInput, meta: RecordMeta, previousColonyId: UUID?): Validated<HarvestEntry> {
        val batchMissing = batches.findLive(input.batchId) == null
        val colonyId = input.colonyId
        val colonyMissing = colonyId != null && colonyId != previousColonyId && db.colonyDao().findLive(colonyId) == null
        return input.toEntity(meta).withRules {
            if (batchMissing) add(ValidationError.BATCH_NOT_FOUND)
            if (colonyMissing) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
