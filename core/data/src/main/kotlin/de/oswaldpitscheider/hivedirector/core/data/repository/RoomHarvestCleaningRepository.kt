package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestCleaning
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestCleaningRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestCleaningInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomHarvestCleaningRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HarvestCleaningRepository {
    private val rows = db.harvestCleaningDao()

    override fun observeAll(): Flow<List<HarvestCleaning>> = rows.observeAllLive().map { list -> list.map { it.toDomain() } }

    override suspend fun find(id: UUID): HarvestCleaning? = rows.findLive(id)?.toDomain()

    override suspend fun create(input: HarvestCleaningInput): WriteResult<HarvestCleaning> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            input.toEntity(stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { rows.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HarvestCleaningInput): WriteResult<HarvestCleaning> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rows.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain()), stamp.today(zones.zone())).saveWith { rows.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = rows.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val cleaning = row.toDomain()
            rows.update(cleaning.copy(meta = stamp.delete(cleaning.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }
}
