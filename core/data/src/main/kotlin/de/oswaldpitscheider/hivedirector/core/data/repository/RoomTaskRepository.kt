package de.oswaldpitscheider.hivedirector.core.data.repository

import androidx.room.withTransaction
import de.oswaldpitscheider.hivedirector.core.data.db.HiveDirectorDatabase
import de.oswaldpitscheider.hivedirector.core.data.db.toDomain
import de.oswaldpitscheider.hivedirector.core.data.db.toEntity
import de.oswaldpitscheider.hivedirector.core.model.Clock
import de.oswaldpitscheider.hivedirector.core.model.DeviceIdProvider
import de.oswaldpitscheider.hivedirector.core.model.IdGenerator
import de.oswaldpitscheider.hivedirector.core.model.RecordMeta
import de.oswaldpitscheider.hivedirector.core.model.Task
import de.oswaldpitscheider.hivedirector.core.model.repository.TaskRepository
import de.oswaldpitscheider.hivedirector.core.model.repository.WriteResult
import de.oswaldpitscheider.hivedirector.core.model.validation.TaskInput
import de.oswaldpitscheider.hivedirector.core.model.validation.Validated
import de.oswaldpitscheider.hivedirector.core.model.validation.ValidationError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.util.UUID
import javax.inject.Inject

class RoomTaskRepository @Inject constructor(
    private val db: HiveDirectorDatabase,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val devices: DeviceIdProvider,
) : TaskRepository {
    private val tasks = db.taskDao()

    override fun observeOpen(): Flow<List<Task>> = tasks.observeOpen().map { rows -> rows.map { it.toDomain() } }

    override fun observeDone(): Flow<List<Task>> = tasks.observeDone().map { rows -> rows.map { it.toDomain() } }

    override fun observe(id: UUID): Flow<Task?> = tasks.observeLive(id).map { it?.toDomain() }

    override suspend fun create(input: TaskInput): WriteResult<Task> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            validate(input, stamp.newMeta(ids), previousColonyId = null).saveWith { tasks.insert(it.toEntity(syncedVersion = null)) }
        }
    }

    override suspend fun update(id: UUID, input: TaskInput): WriteResult<Task> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tasks.findLive(id) ?: return@withTransaction WriteResult.NotFound
            // The done state is kept; it changes only through setDone (RM-21).
            // RS-09: a task of a series stays one when it is changed.
            validate(input, stamp.touch(row.meta.toDomain()), previousColonyId = row.colonyId, doneAt = row.doneAt)
                .keeping { it.copy(rearingSeriesId = row.rearingSeriesId, rearingStep = row.toDomain().rearingStep) }
                .saveWith { tasks.update(it.toEntity(row.meta.syncedVersion)) }
        }
    }

    override suspend fun setDone(id: UUID, done: Boolean): WriteResult<Task> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tasks.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val task = row.toDomain()
            if (done == (task.doneAt != null)) return@withTransaction WriteResult.Saved(task)
            val changed = task.copy(meta = stamp.touch(task.meta), doneAt = if (done) stamp.at else null) // RM-21
            tasks.update(changed.toEntity(row.meta.syncedVersion))
            WriteResult.Saved(changed)
        }
    }

    override suspend fun delete(id: UUID): WriteResult<Unit> {
        val stamp = stamp(clock, devices)
        return db.withTransaction {
            val row = tasks.findLive(id) ?: return@withTransaction WriteResult.NotFound
            val task = row.toDomain()
            tasks.update(task.copy(meta = stamp.delete(task.meta)).toEntity(row.meta.syncedVersion))
            WriteResult.Saved(Unit)
        }
    }

    /** A new or changed colony must be live; an unchanged one is not checked again. */
    private suspend fun validate(input: TaskInput, meta: RecordMeta, previousColonyId: UUID?, doneAt: Instant? = null): Validated<Task> {
        val colonyId = input.colonyId
        val colonyMissing = colonyId != null && colonyId != previousColonyId && db.colonyDao().findLive(colonyId) == null
        return input.toEntity(meta, doneAt).withRules {
            if (colonyMissing) add(ValidationError.COLONY_NOT_FOUND)
        }
    }
}
