package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomHiveRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : HiveRepository {
    private val hives = db.hiveDao()

    /** LO-07: in natural order. */
    override fun observeAll(): Flow<List<Hive>> =
        hives.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(NaturalOrder) { it.number.value }) }

    override fun observe(id: UUID): Flow<Hive?> = hives.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: HiveInput, id: UUID?): WriteResult<Hive> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            if (id != null && hives.exists(id)) return@withTransaction WriteResult.Rejected(setOf(ValidationError.HIVE_EXISTS))
            save(input, stamp.newMeta(ids, id), previous = null) { hives.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun isDeleted(id: UUID): Boolean = hives.isDeleted(id)

    override suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = hives.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val previous = row.toDomain()
            save(input, stamp.touch(previous.meta), previous) { hives.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = hives.findLive(id) ?: return@withTransaction WriteResult.NotFound
            if (hives.hasOpenPlacement(id)) return@withTransaction WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
            // HM-18: placements and inspections keep their soft reference to the deleted hive.
            val hive = row.toDomain()
            hives.update(hive.copy(meta = stamp.delete(hive.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** Validates [input] together with the rules that need the database. Runs inside the caller's transaction. */
    private suspend fun save(input: HiveInput, meta: RecordMeta, previous: Hive?, write: suspend (Hive) -> Unit): WriteResult<Hive> {
        val validated = input.toEntity(meta)
        val hive = (validated as? Validated.Valid)?.value
        val taken = hive != null && numberTaken(hive) // HM-12
        val retiring = input.status == HiveStatus.RETIRED && previous != null && previous.status != HiveStatus.RETIRED
        val occupied = retiring && hives.hasOpenPlacement(meta.id) // HM-16
        return validated.withRules {
            if (taken) add(ValidationError.HIVE_NUMBER_TAKEN)
            if (occupied) add(ValidationError.HIVE_OCCUPIED)
        }.saveWith { write(it) }
    }

    /** Compared in Kotlin, because SQLite ignores case for ASCII letters only. */
    private suspend fun numberTaken(hive: Hive): Boolean =
        hives.findAllLive().any { it.meta.id != hive.meta.id && it.number.equals(hive.number.value, ignoreCase = true) }
}
