package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.Hive
import de.oswaldpitscheider.hivedirector.core.model.HiveStatus
import de.oswaldpitscheider.hivedirector.core.model.HiveStay
import de.oswaldpitscheider.hivedirector.core.model.HiveType
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.HiveStays
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.calculation.NaturalOrder
import de.oswaldpitscheider.hivedirector.core.model.repository.HiveRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.HiveInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomHiveRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : HiveRepository {
    private val hives = db.hiveDao()
    private val stays = db.hiveStayDao()

    /** LO-07: in natural order. */
    override fun observeAll(): Flow<List<Hive>> =
        hives.observeLive().map { rows -> rows.map { it.toDomain() }.sortedWith(compareBy(NaturalOrder) { it.number.value }) }

    override fun observe(id: UUID): Flow<Hive?> = hives.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: HiveInput, id: UUID?): WriteResult<Hive> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            if (id != null && hives.exists(id)) return@withTransaction WriteResult.Rejected(setOf(ValidationError.HIVE_EXISTS))
            save(input, stamp.newMeta(ids, id), previous = null) { hive ->
                hives.insert(hive.toEntity(syncedVersion = null))
                // WA-11: a new hive stands at its apiary from today.
                hive.apiaryId?.let { apiary -> stays.insert(HiveStay(stamp.newMeta(ids), hive.meta.id, apiary, today()).toEntity(syncedVersion = null)) }
            }
        }
    }

    override fun observeStays(hiveId: UUID): Flow<List<HiveStay>> = stays.observeOfHive(hiveId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllStays(): Flow<List<HiveStay>> = stays.observeLive().map { rows -> rows.map { it.toDomain() } }

    override suspend fun migrate(hiveIds: List<UUID>, apiaryId: UUID, date: LocalDate): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            if (hiveIds.any { hives.findLive(it) == null }) return@withTransaction WriteResult.NotFound
            val rows = stays.findLive()
            val synced = rows.associate { it.meta.id to it.meta.syncedVersion }
            when (val plan = HiveStays.migrate(hiveIds, apiaryId, date, today(), rows.map { it.toDomain() })) {
                is HiveStays.Migration.Rejected -> WriteResult.Rejected(setOf(plan.error))
                is HiveStays.Migration.Planned -> {
                    plan.closed.forEach { stays.update(it.copy(meta = stamp.touch(it.meta)).toEntity(synced[it.meta.id])) }
                    plan.started.forEach { hive -> stays.insert(HiveStay(stamp.newMeta(ids), hive, apiaryId, date).toEntity(syncedVersion = null)) }
                    WriteResult.Saved(Unit)
                }
            }
        }
    }

    override suspend fun isDeleted(id: UUID): Boolean = hives.isDeleted(id)

    override suspend fun update(id: UUID, input: HiveInput): WriteResult<Hive> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = hives.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val previous = row.toDomain()
            // WA-13: the apiary changes only by a migration.
            save(input.copy(apiaryId = null), stamp.touch(previous.meta), previous) { hives.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun setType(hiveIds: List<UUID>, type: HiveType?, ownTypeId: UUID?): WriteResult<Int> {
        if (type != null && ownTypeId != null) return WriteResult.Rejected(setOf(ValidationError.HIVE_TWO_TYPES))
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val rows = hiveIds.distinct().map { hives.findLive(it) ?: return@withTransaction WriteResult.NotFound }
            val changing = rows.filter { it.type != type?.code || it.ownTypeId != ownTypeId }
            changing.forEach { row ->
                val hive = row.toDomain()
                hives.update(hive.copy(meta = stamp.touch(hive.meta), type = type, ownTypeId = ownTypeId).toEntity(row.meta.syncedVersion))
            }
            WriteResult.Saved(changing.size)
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = hives.findLive(id) ?: return@withTransaction WriteResult.NotFound
            if (hives.hasOpenPlacement(id)) return@withTransaction WriteResult.Rejected(setOf(ValidationError.HIVE_OCCUPIED))
            // HM-18: placements and inspections keep their soft reference to the deleted hive.
            val hive = row.toDomain()
            val deleted = stamp.delete(hive.meta)
            hives.update(hive.copy(meta = deleted).toEntity(row.meta.syncedVersion))
            // The stays go with their hive, with the same deletedAt, so a cancelled deletion brings them back (SY-18).
            stays.deleteLiveOfHive(id, checkNotNull(deleted.deletedAt), deleted.updatedBy)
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

    private fun today(): LocalDate = clock.now().atZone(zones.zone()).toLocalDate()

    /** Compared in Kotlin, because SQLite ignores case for ASCII letters only. */
    private suspend fun numberTaken(hive: Hive): Boolean =
        hives.findAllLive().any { it.meta.id != hive.meta.id && it.number.equals(hive.number.value, ignoreCase = true) }
}
