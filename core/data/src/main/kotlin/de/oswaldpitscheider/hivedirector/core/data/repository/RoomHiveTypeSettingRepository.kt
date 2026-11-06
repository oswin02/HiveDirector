package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.HiveTypeSetting
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveTypeSettingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveTypeSettingInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class RoomHiveTypeSettingRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val devices: DeviceIdProvider,
) : HiveTypeSettingRepository {
    private val settings = db.hiveTypeSettingDao()

    override fun observeAll(): Flow<List<HiveTypeSetting>> = settings.observeLive().map { rows -> rows.map { it.toDomain() } }

    override suspend fun save(input: HiveTypeSettingInput): WriteResult<HiveTypeSetting> {
        val stamp = stamp(clock, devices)
        val id = HiveTypeSetting.idOf(input.code)
        return db.withTransaction {
            val row = settings.find(id)
            val previous = row?.meta?.toDomain()
            // A record deleted on another device comes back with the next change, as a newer version.
            val meta = when {
                previous == null -> RecordMeta.create(id, stamp.at, stamp.by)
                previous.isDeleted -> previous.copy(version = previous.version + 1, updatedAt = stamp.at, updatedBy = stamp.by, deletedAt = null)
                else -> stamp.touch(previous)
            }
            input.toEntity(meta).saveWith { setting ->
                if (row == null) settings.insert(setting.toEntity(syncedVersion = null)) else settings.update(setting.toEntity(row.meta.syncedVersion))
            }
        }
    }

    override suspend fun reset(code: HiveType): WriteResult<Unit> =
        when (val result = save(HiveTypeSettingInput(code))) {
            is WriteResult.Saved -> WriteResult.Saved(Unit)
            is WriteResult.Rejected -> WriteResult.Rejected(result.errors)
            WriteResult.NotFound -> WriteResult.NotFound
        }
}
