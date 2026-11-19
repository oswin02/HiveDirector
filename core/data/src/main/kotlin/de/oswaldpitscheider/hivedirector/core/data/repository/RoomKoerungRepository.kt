package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.KoerungResult
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.repository.KoerungRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.KoerungResultInput
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomKoerungRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : KoerungRepository {
    private val results = db.koerungResultDao()

    override fun observeAll(): Flow<List<KoerungResult>> = results.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<KoerungResult?> = results.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: KoerungResultInput): WriteResult<KoerungResult> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            if (db.queenDao().findLive(input.queenId) == null) return@withTransaction WriteResult.Rejected(setOf(ValidationError.QUEEN_NOT_FOUND))
            input.toEntity(stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { results.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: KoerungResultInput): WriteResult<KoerungResult> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = results.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.copy(queenId = row.queenId).toEntity(stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { results.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = results.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val result = row.toDomain()
            results.update(result.copy(meta = stamp.delete(result.meta)).toEntity(row.meta.syncedVersion))
            db.attachmentDao().deleteLiveOfKoerung(id, stamp.at, stamp.by)
            WriteResult.Saved(Unit)
        }
    }
}
