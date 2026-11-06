package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.HarvestContainer
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.HarvestContainerRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HarvestContainerInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class RoomHarvestContainerRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : HarvestContainerRepository {
    private val containers = db.harvestContainerDao()

    override fun observeAll(): Flow<List<HarvestContainer>> =
        containers.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(NaturalOrder) { it.name }) }

    override suspend fun create(input: HarvestContainerInput, id: UUID?): WriteResult<HarvestContainer> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            // A label printed in advance names a container once; its UUID is taken, also when that container was deleted.
            if (id != null && containers.exists(id)) return@withTransaction WriteResult.Rejected(setOf(ValidationError.CONTAINER_NAME_TAKEN))
            save(input, stamp.newMeta(ids, id)) { containers.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: HarvestContainerInput): WriteResult<HarvestContainer> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = containers.findLive(id) ?: return@withTransaction WriteResult.NotFound
            save(input, stamp.touch(row.meta.toDomain())) { containers.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = containers.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val container = row.toDomain()
            containers.update(container.copy(meta = stamp.delete(container.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    override suspend fun isDeleted(id: UUID): Boolean = containers.isDeleted(id)

    private suspend fun save(input: HarvestContainerInput, meta: RecordMeta, write: suspend (HarvestContainer) -> Unit): WriteResult<HarvestContainer> {
        val validated = input.toEntity(meta)
        val name = (validated as? Validated.Valid)?.value?.name
        // Compared in Kotlin, because SQLite ignores case for ASCII letters only.
        val taken = name != null && containers.findAllLive().any { it.meta.id != meta.id && it.name.equals(name, ignoreCase = true) }
        return validated.withRules { if (taken) add(ValidationError.CONTAINER_NAME_TAKEN) }.saveWith { write(it) }
    }
}
