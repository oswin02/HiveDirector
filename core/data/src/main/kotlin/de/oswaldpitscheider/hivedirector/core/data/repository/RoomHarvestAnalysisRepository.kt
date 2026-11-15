package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestAnalysis
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestAnalysisRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestAnalysisInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomHarvestAnalysisRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestAnalysisRepository {
    private val analyses = db.harvestAnalysisDao()

    override fun observeAll(): Flow<List<HarvestAnalysis>> = analyses.observeAllLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeOfBatch(batchId: UUID): Flow<List<HarvestAnalysis>> =
        analyses.observeLiveOfBatch(batchId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(input: HarvestAnalysisInput): WriteResult<HarvestAnalysis> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { analyses.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HarvestAnalysisInput): WriteResult<HarvestAnalysis> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = analyses.findLive(id) ?: return@withTransaction WriteResult.NotFound
            validate(input.copy(batchId = row.batchId), stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { analyses.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = analyses.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val analysis = row.toDomain()
            analyses.update(analysis.copy(meta = stamp.delete(analysis.meta)).toEntity(row.meta.syncedVersion))
            // HQ-06: the lab reports share the analysis' deletedAt, so they can be restored together (ADR 0010).
            db.attachmentDao().deleteLiveOfAnalysis(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: HarvestAnalysisInput, meta: RecordMeta, today: java.time.LocalDate): Validated<HarvestAnalysis> {
        val batchMissing = db.harvestBatchDao().findLive(input.batchId) == null
        return input.toEntity(meta, today).withRules { if (batchMissing) add(ValidationError.BATCH_NOT_FOUND) }
    }
}
