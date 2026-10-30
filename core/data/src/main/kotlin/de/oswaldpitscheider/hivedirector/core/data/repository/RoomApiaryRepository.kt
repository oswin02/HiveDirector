package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Apiary
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.repository.ApiaryRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ApiaryInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoomApiaryRepository(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : ApiaryRepository {
    private val apiaries = db.apiaryDao()
    private val hives = db.hiveDao()

    override fun observeAll(): Flow<List<Apiary>> = apiaries.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Apiary?> = apiaries.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: ApiaryInput): WriteResult<Apiary> {
        val stamp = stamp(clock, devices)
        return when (val apiary = input.toEntity(stamp.newMeta(ids))) {
            is Validated.Invalid -> WriteResult.Rejected(apiary.errors)
            is Validated.Valid -> {
                apiaries.insert(apiary.value.toEntity(syncedVersion = null))
                WriteResult.Saved(apiary.value)
            }
        }
    }

    override suspend fun update(id: UUID, input: ApiaryInput): WriteResult<Apiary> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = apiaries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            when (val apiary = input.toEntity(stamp.touch(row.meta.toDomain()))) {
                is Validated.Invalid -> WriteResult.Rejected(apiary.errors)
                is Validated.Valid -> {
                    apiaries.update(apiary.value.toEntity(row.meta.syncedVersion))
                    WriteResult.Saved(apiary.value)
                }
            }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = apiaries.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val apiary = row.toDomain()
            apiaries.update(apiary.copy(meta = stamp.delete(apiary.meta)).toEntity(row.meta.syncedVersion))
            // HM-03: the hives stay, without the apiary. Soft reference, so no cascade.
            hives.findLiveByApiary(id).forEach { hiveRow ->
                val hive = hiveRow.toDomain()
                hives.update(hive.copy(meta = stamp.touch(hive.meta), apiaryId = null).toEntity(hiveRow.meta.syncedVersion))
            }
            WriteResult.Saved(Unit)
        }
    }
}
