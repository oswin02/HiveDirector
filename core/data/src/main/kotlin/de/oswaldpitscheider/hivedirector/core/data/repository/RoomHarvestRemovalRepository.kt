package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.Grams
import de.oswaldpitscheider.hivedirector.core.model.HarvestRemoval
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestRemovalRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestRemovalInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

class RoomHarvestRemovalRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestRemovalRepository {
    private val removals = db.harvestRemovalDao()

    override fun observeAll(): Flow<List<HarvestRemoval>> = removals.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observeOfColony(colonyId: UUID): Flow<List<HarvestRemoval>> =
        removals.observeLiveOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun create(input: HarvestRemovalInput, combWeight: Grams?): WriteResult<HarvestRemoval> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val colonyMissing = db.colonyDao().findLive(input.colonyId) == null
            validate(input, stamp.newMeta(ids), stamp.today(zones.zone()), combWeight, colonyMissing)
                .saveWith { removals.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HarvestRemovalInput, combWeight: Grams?): WriteResult<HarvestRemoval> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = removals.findLive(id) ?: return@withTransaction WriteResult.NotFound
            // The colony of a removal stays; a deleted colony does not block correcting its removals (HV-24).
            val validated = validate(input.copy(colonyId = row.colonyId), stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()), combWeight, colonyMissing = false)
            when (validated) {
                is Validated.Valid -> Validated.Valid(validated.value.copy(extractionId = row.extractionId))
                is Validated.Invalid -> validated
            }.saveWith { removals.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = removals.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val removal = row.toDomain()
            removals.update(removal.copy(meta = stamp.delete(removal.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private fun validate(
        input: HarvestRemovalInput,
        meta: RecordMeta,
        today: LocalDate,
        combWeight: Grams?,
        colonyMissing: Boolean,
    ): Validated<HarvestRemoval> = input.toEntity(meta, today, combWeight).withRules {
        if (colonyMissing) add(ValidationError.COLONY_NOT_FOUND)
    }
}
