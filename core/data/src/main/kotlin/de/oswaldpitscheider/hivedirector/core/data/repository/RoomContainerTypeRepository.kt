package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.ContainerType
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.ContainerTypeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.ContainerTypeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomContainerTypeRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : ContainerTypeRepository {
    private val types = db.containerTypeDao()

    override fun observeAll(): Flow<List<ContainerType>> =
        types.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override fun observeUsage(): Flow<Map<UUID, Int>> = types.observeUsage()

    override suspend fun create(input: ContainerTypeInput): WriteResult<ContainerType> {
        val stamp = stamp(clock, devices)
        return db.withTransaction { save(input, stamp.newMeta(ids)) { types.insert(it.toEntity(syncedVersion = null)) } }
    }

    override suspend fun update(id: UUID, input: ContainerTypeInput): WriteResult<ContainerType> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = types.findLive(id) ?: return@withTransaction WriteResult.NotFound
            save(input, stamp.touch(row.meta.toDomain())) { types.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = types.findLive(id) ?: return@withTransaction WriteResult.NotFound
            if (types.isInUse(id)) return@withTransaction WriteResult.Rejected(setOf(ValidationError.CONTAINER_TYPE_IN_USE))
            val type = row.toDomain()
            types.update(type.copy(meta = stamp.delete(type.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** Validates [input] together with the unique name (HV-28). Runs inside the caller's transaction. */
    private suspend fun save(input: ContainerTypeInput, meta: RecordMeta, write: suspend (ContainerType) -> Unit): WriteResult<ContainerType> {
        val validated = input.toEntity(meta)
        val name = (validated as? Validated.Valid)?.value?.name
        // Compared in Kotlin, because SQLite ignores case for ASCII letters only.
        val taken = name != null && types.findAllLive().any { it.meta.id != meta.id && it.name.equals(name, ignoreCase = true) }
        return validated.withRules { if (taken) add(ValidationError.CONTAINER_TYPE_NAME_TAKEN) }.saveWith { write(it) }
    }
}
