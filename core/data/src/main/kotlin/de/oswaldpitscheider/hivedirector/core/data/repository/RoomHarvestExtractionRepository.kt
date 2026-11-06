package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestExtraction
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestExtractionRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestExtractionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomHarvestExtractionRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestExtractionRepository {
    private val extractions = db.harvestExtractionDao()
    private val removals = db.harvestRemovalDao()

    override fun observeAll(): Flow<List<HarvestExtraction>> = extractions.observeAllLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestExtraction>> =
        extractions.observeLiveOfBatch(batchId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun record(input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction> {
        val stamp = stamp(clock, devices)
        return db.withTransaction { save(input, stamp.newMeta(ids), removalIds, stamp, previous = null) }
    }

    override suspend fun update(id: UUID, input: HarvestExtractionInput, removalIds: Set<UUID>): WriteResult<HarvestExtraction> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = extractions.findLive(id) ?: return@withTransaction WriteResult.NotFound
            save(input.copy(batchId = row.batchId), stamp.touch(row.meta.toDomain()), removalIds, stamp, previous = row.meta.syncedVersion to id)
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = extractions.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val extraction = row.toDomain()
            // HV-24: the removals point at a deleted extraction and are open again, nothing else changes.
            extractions.update(extraction.copy(meta = stamp.delete(extraction.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** Validates, saves the extraction and gives it exactly [removalIds]. Runs inside the caller's transaction. */
    private suspend fun save(
        input: HarvestExtractionInput,
        meta: RecordMeta,
        removalIds: Set<UUID>,
        stamp: RecordStamp,
        previous: Pair<Int?, UUID>?,
    ): WriteResult<HarvestExtraction> {
        val batchMissing = db.harvestBatchDao().findLive(input.batchId) == null
        val live = extractions.liveIds()
        val chosen = removalIds.map { removals.findLive(it) }
        // A removal is available when it is in no live extraction, or already in this one.
        val unavailable = chosen.any { row -> row == null || (row.extractionId != null && row.extractionId in live && row.extractionId != meta.id) }
        val validated = input.toEntity(meta, stamp.today(zones.zone())).withRules {
            if (batchMissing) add(ValidationError.BATCH_NOT_FOUND)
            if (unavailable) add(ValidationError.REMOVAL_NOT_AVAILABLE)
        }
        if (validated !is Validated.Valid) return validated.saveWith { }
        val extraction = validated.value
        if (previous == null) extractions.insert(extraction.toEntity(syncedVersion = null)) else extractions.update(extraction.toEntity(previous.first))
        // The ones taken out are open again: they no longer point at this extraction.
        removals.liveOfExtraction(meta.id).filter { it.meta.id !in removalIds }.forEach { row ->
            removals.update(row.copy(meta = row.meta.copy(version = row.meta.version + 1, updatedAt = stamp.at, updatedBy = stamp.by), extractionId = null))
        }
        chosen.filterNotNull().filter { it.extractionId != meta.id }.forEach { row ->
            removals.update(row.copy(meta = row.meta.copy(version = row.meta.version + 1, updatedAt = stamp.at, updatedBy = stamp.by), extractionId = meta.id))
        }
        return WriteResult.Saved(extraction)
    }
}
