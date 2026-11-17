package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HoneyCorrection
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.BatchStock
import de.oswaldpitscheider.hivedirector.core.model.calculation.HoneyStock
import de.oswaldpitscheider.hivedirector.core.model.repository.HoneyStockRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HoneyCorrectionInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomHoneyStockRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HoneyStockRepository {
    private val sales = db.salesDao()

    override fun observeAll(exceptSale: UUID?): Flow<List<BatchStock>> = combine(
        db.harvestBatchDao().observeLive(),
        db.harvestEntryDao().observeAllLive(),
        db.harvestExtractionDao().observeAllLive(),
        db.harvestFillingDao().observeAllLive(),
        combine(sales.observeVisibleLines(), sales.observeLiveCorrections()) { lines, corrections -> lines to corrections },
    ) { batches, entries, extractions, fillings, (lines, corrections) ->
        val entryList = entries.map { it.toDomain() }
        val extractionList = extractions.map { it.toDomain() }
        val fillingList = fillings.map { it.toDomain() }
        val lineList = lines.map { it.toDomain() }
        val correctionList = corrections.map { it.toDomain() }
        batches.map { HoneyStock.of(it.toDomain(), entryList, extractionList, fillingList, lineList, correctionList, exceptSale) }
    }

    override fun observeBatch(batchId: UUID): Flow<BatchStock?> = observeAll().map { list -> list.find { it.batch.meta.id == batchId } }

    override fun observeCorrections(batchId: UUID): Flow<List<HoneyCorrection>> =
        sales.observeLiveCorrectionsOfBatch(batchId).map { rows -> rows.map { it.toDomain() } }

    override fun observeCorrection(id: UUID): Flow<HoneyCorrection?> = sales.observeLiveCorrection(id).map { it?.toDomain() }

    override suspend fun create(input: HoneyCorrectionInput): WriteResult<HoneyCorrection> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { sales.insertCorrection(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HoneyCorrectionInput): WriteResult<HoneyCorrection> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveCorrection(id) ?: return@withTransaction WriteResult.NotFound
            // The batch of a correction does not change; the screen does not offer it.
            validate(input.copy(batchId = row.batchId), stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { sales.updateCorrection(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = sales.findLiveCorrection(id) ?: return@withTransaction WriteResult.NotFound
            val record = row.toDomain()
            sales.updateCorrection(record.copy(meta = stamp.delete(record.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: HoneyCorrectionInput, meta: de.oswaldpitscheider.hivedirector.core.model.RecordMeta, today: java.time.LocalDate) =
        input.toEntity(meta, today).withRules {
            if (input.batchId != null && db.harvestBatchDao().findLive(input.batchId!!) == null) add(ValidationError.BATCH_NOT_FOUND)
        }
}
