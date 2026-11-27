package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.Feeding
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.TimeZoneProvider
import de.oswaldpitscheider.hivedirector.core.model.calculation.Placements
import de.oswaldpitscheider.hivedirector.core.model.repository.FeedingRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.FeedingInput
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject

/** FD-04 to FD-07: feedings of the colonies; the task to feed again is made in the same transaction. */
class RoomFeedingRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
    private val zones: TimeZoneProvider,
) : FeedingRepository {
    private val feedings = db.feedingDao()
    private val tasks by lazy { RoomTaskRepository(db, clock, ids, devices) }

    private class Rollback(val errors: Set<ValidationError>) : RuntimeException()

    override fun observeOfColony(colonyId: UUID): Flow<List<Feeding>> = feedings.observeOfColony(colonyId).map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Feeding?> = feedings.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: FeedingInput, followUp: TaskInput?): WriteResult<Feeding> {
        val stamp = stamp(clock, devices)
        return try {
            db.withTransaction {
                val saved = validate(input, stamp.newMeta(ids), stamp.today(zones.zone())).saveWith { feedings.insert(it.toEntity(syncedVersion = null)) }
                if (saved is WriteResult.Saved && followUp != null) {
                    (tasks.create(followUp) as? WriteResult.Rejected)?.let { throw Rollback(it.errors) }
                }
                saved
            }
        } catch (rollback: Rollback) {
            WriteResult.Rejected(rollback.errors)
        }
    }

    override suspend fun update(id: UUID, input: FeedingInput): WriteResult<Feeding> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = feedings.findLive(id) ?: return@withTransaction WriteResult.NotFound
            // FD-07: the feeding stays with its colony.
            validate(input.copy(colonyId = row.colonyId), stamp.touch(row.meta.toDomain()), stamp.today(zones.zone()))
                .saveWith { feedings.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = feedings.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val change = row.toDomain()
            feedings.update(change.copy(meta = stamp.delete(change.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    private suspend fun validate(input: FeedingInput, meta: RecordMeta, today: LocalDate): Validated<Feeding> {
        val colonyLive = db.colonyDao().findLive(input.colonyId) != null
        // FD-05: the hive of the placement on the date, determined on every save.
        val placements = db.colonyPlacementDao().findLiveOfColony(input.colonyId).map { it.toDomain() }
        val hiveId = Placements.hiveOn(input.colonyId, input.date, placements)
        return input.toEntity(meta, today, hiveId).withRules {
            if (!colonyLive) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
