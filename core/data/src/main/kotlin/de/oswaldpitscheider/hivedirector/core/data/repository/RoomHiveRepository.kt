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
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoomHiveRepository(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : HiveRepository {
    private val hives = db.hiveDao()

    override fun observeAll(): Flow<List<Hive>> = hives.observeLive().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Hive?> = hives.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: HiveInput): WriteResult<Hive> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            save(input, stamp.newMeta(ids), previous = null) { hives.insert(it.toEntity(syncedVersion = null)) }
        }
    }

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

    /** Validates [input], then the rules that need the database. Runs inside the caller's transaction. */
    private suspend fun save(input: HiveInput, meta: RecordMeta, previous: Hive?, write: suspend (Hive) -> Unit): WriteResult<Hive> {
        val hive = when (val validated = input.toEntity(meta)) {
            is Validated.Invalid -> return WriteResult.Rejected(validated.errors)
            is Validated.Valid -> validated.value
        }
        val errors = buildSet {
            if (numberTaken(hive)) add(ValidationError.HIVE_NUMBER_TAKEN) // HM-12
            val retiring = hive.status == HiveStatus.RETIRED && previous?.status != HiveStatus.RETIRED
            if (retiring && previous != null && hives.hasOpenPlacement(hive.meta.id)) add(ValidationError.HIVE_OCCUPIED) // HM-16
        }
        if (errors.isNotEmpty()) return WriteResult.Rejected(errors)
        write(hive)
        return WriteResult.Saved(hive)
    }

    /** Compared in Kotlin, because SQLite ignores case for ASCII letters only. */
    private suspend fun numberTaken(hive: Hive): Boolean =
        hives.findAllLive().any { it.meta.id != hive.meta.id && it.number.equals(hive.number.value, ignoreCase = true) }
}
