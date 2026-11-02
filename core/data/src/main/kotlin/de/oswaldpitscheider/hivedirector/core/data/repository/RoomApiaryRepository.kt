package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomApiaryRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : ApiaryRepository {
    private val apiaries = db.apiaryDao()
    private val stays = db.hiveStayDao()

    /** LO-07: in natural order. */
    override fun observeAll(): Flow<List<Apiary>> =
        apiaries.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observe(id: UUID): Flow<Apiary?> = apiaries.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: ApiaryInput): WriteResult<Apiary> {
        val stamp = stamp(clock, devices)
        return input.toEntity(stamp.newMeta(ids)).saveWith { apiaries.insert(it.toEntity(syncedVersion = null)) }
    }

    override suspend fun update(id: UUID, input: ApiaryInput): WriteResult<Apiary> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = apiaries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            input.toEntity(stamp.touch(row.meta.toDomain())).saveWith { apiaries.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = apiaries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val apiary = row.toDomain()
            apiaries.update(apiary.copy(meta = stamp.delete(apiary.meta)).toEntity(row.meta.syncedVersion))
            // HM-03: the hives stay, without an apiary; their open stays there end today and keep the history (WA-11).
            val today = clock.now().atZone(zones.zone()).toLocalDate()
            stays.findOpenAt(id).forEach { stayRow ->
                val stay = stayRow.toDomain()
                stays.update(stay.copy(meta = stamp.touch(stay.meta), to = today).toEntity(stayRow.meta.syncedVersion))
            }
            WriteResult.Saved(Unit)
        }
    }
}
