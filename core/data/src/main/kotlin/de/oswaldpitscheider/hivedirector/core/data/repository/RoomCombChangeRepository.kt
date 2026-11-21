package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.CombChange
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.CombChangeRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.CombChangeInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** CB-02 to CB-05: combs and boxes of the colonies; the task to cut drone brood is made in the same transaction. */
class RoomCombChangeRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : CombChangeRepository {
    private val changes = db.combChangeDao()
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }

    private class Rollback(val errors: Set<ValidationError>) : RuntimeException()

    override fun observeOfColony(colonyId: UUID): Flow<List<CombChange>> = changes.observeOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<CombChange?> = changes.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: CombChangeInput, followUp: TaskInput?): WriteResult<CombChange> {
        val stamp = stamp(clock, devices)
        return try {
            db.withTransaction {
                val saved = validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { changes.insert(it.toEntity(syncedVersion = null)) }
                if (saved is WriteResult.Saved && followUp != null) {
                    (tasks.create(followUp) as? WriteResult.Rejected)?.let { throw Rollback(it.errors) }
                }
                saved
            }
        } catch (rollback: Rollback) {
            WriteResult.Rejected(rollback.errors)
        }
    }

    override suspend fun update(id: UUID, input: CombChangeInput): WriteResult<CombChange> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = changes.findLive(id) ?: return@withTransaction WriteResult.NotFound
            // CB-05: the record stays with its colony.
            validate(input.copy(colonyId = row.colonyId), stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { changes.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = changes.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val change = row.toDomain()
            changes.update(change.copy(meta = stamp.delete(change.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: CombChangeInput, meta: RecordMeta, today: LocalDate): Validated<CombChange> {
        val colonyLive = db.colonyDao().findLive(input.colonyId) != null
        // CB-03: the hive of the placement on the date, determined on every save.
        val placements = db.colonyPlacementDao().findLiveOfColony(input.colonyId).map { it.toDomain() }
        val hiveId = Placements.hiveOn(input.colonyId, input.date, placements)
        return input.toEntity(meta, today, hiveId).withRules {
            if (!colonyLive) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
